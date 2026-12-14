#![forbid(unsafe_code)]
//! Host-only prototypes: RGBA8 downsampling, periodic value noise, and height meshes.
//! No Android/JNI, allocations, global state, threads, or external dependencies in the kernel.

pub mod field;
pub mod season;
pub mod sky;
pub mod weather;
pub mod water;
pub mod fire;
pub mod aquarium;
pub mod glass;

pub const MAX_SIDE: usize = 8192;
pub const MAX_PIXELS: usize = 8_400_000;

#[derive(Debug, PartialEq, Eq)]
pub enum Error { Dimensions, InputLength, OutputLength }

pub fn dimensions(width: usize, height: usize) -> Result<(usize, usize, usize, usize), Error> {
    if width == 0 || height == 0 || width > MAX_SIDE || height > MAX_SIDE {
        return Err(Error::Dimensions);
    }
    let pixels = width.checked_mul(height).filter(|&n| n <= MAX_PIXELS).ok_or(Error::Dimensions)?;
    let (w,h) = (width.div_ceil(2),height.div_ceil(2));
    Ok((w,h,pixels.checked_mul(4).ok_or(Error::Dimensions)?,
        w.checked_mul(h).and_then(|n| n.checked_mul(4)).ok_or(Error::Dimensions)?))
}

/// Caller owns distinct buffers. Edge tiles average only existing pixels.
/// Each premultiplied channel, including alpha, uses round-half-up integer arithmetic.
pub fn half_box_rgba(input: &[u8], width: usize, height: usize, output: &mut [u8]) -> Result<(), Error> {
    let (out_w,out_h,src_len,dst_len)=dimensions(width,height)?;
    if input.len()!=src_len { return Err(Error::InputLength); }
    if output.len()!=dst_len { return Err(Error::OutputLength); }
    for y in 0..out_h {
        for x in 0..out_w {
            let x0=x*2;
            let y0=y*2;
            let x1=(x0+2).min(width);
            let y1=(y0+2).min(height);
            let mut sums=[0u32;4];
            for sy in y0..y1 {
                for sx in x0..x1 {
                    let i=(sy*width+sx)*4;
                    for k in 0..4 { sums[k]+=u32::from(input[i+k]); }
                }
            }
            let n=((x1-x0)*(y1-y0)) as u32;
            let o=(y*out_w+x)*4;
            for k in 0..4 { output[o+k]=((sums[k]+n/2)/n) as u8; }
        }
    }
    Ok(())
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test] fn exact_average() {
        let input=[0,0,0,0, 40,20,10,40, 100,60,30,100, 200,100,50,200];
        let mut out=[0;4];
        assert_eq!(Ok(()),half_box_rgba(&input,2,2,&mut out));
        assert_eq!([85,45,23,85],out);
    }
    #[test] fn odd_edges_and_rounding() {
        let input=[1,1,1,255, 2,2,2,255, 9,9,9,255,
                   3,3,3,255, 4,4,4,255, 7,7,7,255,
                   10,10,10,255, 20,20,20,255, 30,30,30,255];
        let mut out=[0;16];
        half_box_rgba(&input,3,3,&mut out).unwrap();
        assert_eq!([3,3,3,255,8,8,8,255,15,15,15,255,30,30,30,255],out);
    }
    #[test] fn invalid_inputs_do_not_mutate_output() {
        let mut out=[7;4];
        assert_eq!(Err(Error::Dimensions),half_box_rgba(&[],usize::MAX,1,&mut out));
        assert_eq!(Err(Error::Dimensions),half_box_rgba(&[],0,1,&mut out));
        assert_eq!(Err(Error::Dimensions),half_box_rgba(&[],8192,8192,&mut out));
        assert_eq!(Err(Error::InputLength),half_box_rgba(&[0;3],1,1,&mut out));
        assert_eq!(Err(Error::OutputLength),half_box_rgba(&[0;8],2,1,&mut out[..3]));
        assert_eq!([7;4],out);
    }
    #[test] fn single_pixel() {
        let mut out=[0;4];
        half_box_rgba(&[10,20,30,40],1,1,&mut out).unwrap();
        assert_eq!([10,20,30,40],out);
    }
}
