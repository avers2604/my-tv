//! Host-only bounded procedural value-noise field and height grid.
//! Fixed point arithmetic gives byte-for-byte Java/Rust comparison.
//! Not FastNoiseLite equivalence or a physically based renderer.
use crate::Error;
pub const MAX_GRID: usize = 256;
const Q: u32 = 256;

fn grid(w: usize,h: usize) -> Result<usize,Error> {
    if !(2..=MAX_GRID).contains(&w) || !(2..=MAX_GRID).contains(&h) {
        return Err(Error::Dimensions);
    }
    Ok(w*h)
}

fn lattice(seed:u32,x:u32,y:u32)->u32 {
    let mut v=seed ^ x.wrapping_mul(0x9e3779b9) ^ y.wrapping_mul(0x85ebca6b);
    v ^= v >> 16;
    v=v.wrapping_mul(0x7feb352d);
    v ^= v >> 15;
    v=v.wrapping_mul(0x846ca68b);
    v ^= v >> 16;
    v & 0xffff
}
fn smooth(t:u32)->u32 {
    (t*t*(3*Q-2*t)+Q*Q/2)/(Q*Q)
}
fn lerp(a:u32,b:u32,t:u32)->u32 {
    (a*(Q-t)+b*t+Q/2)/Q
}
fn coordinate(i:usize,size:usize,cells:u32)->(u32,u32,u32) {
    let pos=i as u32*cells*Q/(size as u32-1);
    let cell=(pos/Q)%cells;
    (cell,(cell+1)%cells,smooth(pos%Q))
}

/// One bounded field, row-major unsigned 16-bit samples. Both opposite edges match.
/// Invalid parameters or buffer sizes leave output untouched.
pub fn tile_field(seed:u32,width:usize,height:usize,cells:u32,out:&mut [u16])->Result<(),Error>{
    let n=grid(width,height)?;
    if !(1..=16).contains(&cells){return Err(Error::Dimensions);}
    if out.len()!=n{return Err(Error::OutputLength);}
    for y in 0..height {
        let (y0,y1,ty)=coordinate(y,height,cells);
        for x in 0..width {
            let (x0,x1,tx)=coordinate(x,width,cells);
            let a=lerp(lattice(seed,x0,y0),lattice(seed,x1,y0),tx);
            let b=lerp(lattice(seed,x0,y1),lattice(seed,x1,y1),tx);
            out[y*width+x]=lerp(a,b,ty) as u16;
        }
    }
    Ok(())
}

pub fn mesh_lengths(width:usize,height:usize)->Result<(usize,usize),Error>{
    let n=grid(width,height)?;
    Ok((n*3,(width-1)*(height-1)*6))
}

/// xyz normalized unsigned 16-bit vertices, z = field sample.
/// Two consistently wound triangles per cell, u32 indices (no 16-bit overflow).
pub fn height_mesh(width:usize,height:usize,field:&[u16],vertices:&mut[u16],
                   indices:&mut[u32])->Result<(),Error>{
    let (vlen,ilen)=mesh_lengths(width,height)?;
    if field.len()!=vlen/3{return Err(Error::InputLength);}
    if vertices.len()!=vlen||indices.len()!=ilen{return Err(Error::OutputLength);}
    for y in 0..height{
        for x in 0..width{
            let i=y*width+x;
            vertices[3*i]=(x*65535/(width-1)) as u16;
            vertices[3*i+1]=(y*65535/(height-1)) as u16;
            vertices[3*i+2]=field[i];
        }
    }
    for y in 0..height-1{
        for x in 0..width-1{
            let a=(y*width+x) as u32;
            let b=a+1;
            let c=a+width as u32;
            let d=c+1;
            let i=(y*(width-1)+x)*6;
            indices[i..i+6].copy_from_slice(&[a,b,c,b,d,c]);
        }
    }
    Ok(())
}

#[cfg(test)]
mod tests{
    use super::*;
    #[test] fn seamless_and_seeded(){
        let (w,h)=(13,9);
        let mut a=[0u16;117];let mut b=a;let mut c=a;
        tile_field(42,w,h,4,&mut a).unwrap();
        tile_field(42,w,h,4,&mut b).unwrap();
        tile_field(43,w,h,4,&mut c).unwrap();
        assert_eq!(a,b);assert_ne!(a,c);
        assert!(a.iter().any(|&x|x!=a[0]));
        for y in 0..h{assert_eq!(a[y*w],a[y*w+w-1]);}
        for x in 0..w{assert_eq!(a[x],a[(h-1)*w+x]);}
    }
    #[test] fn one_cell_zero_seed(){
        let mut a=[99u16;16];
        tile_field(0,4,4,1,&mut a).unwrap();
        assert_eq!([0;16],a);
    }
    #[test] fn rejects_without_mutation(){
        let mut a=[7u16;4];
        assert_eq!(Err(Error::Dimensions),tile_field(1,1,4,3,&mut a));
        assert_eq!(Err(Error::Dimensions),tile_field(1,257,2,3,&mut a));
        assert_eq!(Err(Error::Dimensions),tile_field(1,2,2,17,&mut a));
        assert_eq!(Err(Error::OutputLength),tile_field(1,2,3,2,&mut a));
        assert_eq!([7;4],a);
        let mut v=[7u16;12];let mut i=[8u32;6];
        assert_eq!(Err(Error::InputLength),height_mesh(2,2,&a[..3],&mut v,&mut i));
        assert_eq!(Err(Error::OutputLength),height_mesh(2,2,&a,&mut v,&mut i[..5]));
        assert_eq!([7;12],v);assert_eq!([8;6],i);
    }
    #[test] fn exact_mesh(){
        let mut v=[0;12];let mut i=[0;6];
        height_mesh(2,2,&[1,2,3,4],&mut v,&mut i).unwrap();
        assert_eq!([0,0,1,65535,0,2,0,65535,3,65535,65535,4],v);
        assert_eq!([0,1,2,1,3,2],i);
    }
    #[test] fn max_grid_indices_are_bounded(){
        let (w,h)=(256,256);
        let mut f=vec![0;w*h];
        tile_field(u32::MAX,w,h,16,&mut f).unwrap();
        let (nv,ni)=mesh_lengths(w,h).unwrap();
        let mut v=vec![0;nv];let mut i=vec![0;ni];
        height_mesh(w,h,&f,&mut v,&mut i).unwrap();
        assert_eq!(Some(&65535),i.iter().max());
        assert_eq!(390150,i.len());
    }
}
