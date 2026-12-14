//! Bounded host-only candidate for PhotoNatureMotion cloud masks.
//! Produces ARGB words; zero-weight mask pixels are exactly transparent.
use crate::Error;
use std::f64::consts::PI;

pub const MAX_WIDTH: usize=320;
pub const MAX_HEIGHT: usize=180;
pub const FRAMES: i32=8;

fn pixel(mask:u32,x:f32,y:f32,frame:i32)->u32 {
    let weight=((mask>>16)&255)*(mask>>24)/255;
    if weight==0 {return 0;}
    let p=2.0*PI*f64::from(frame.rem_euclid(FRAMES))/f64::from(FRAMES);
    // Match Java's float coordinate arithmetic before promotion to double.
    let f=0.48*(f64::from(13.0*x+5.0*y)+p).sin()
        +0.28*(f64::from(25.0*x-9.0*y)-p).sin()
        +0.24*(f64::from(8.0*x+17.0*y)+2.0*p).cos();
    let a=(weight as f32*((0.42+0.70*f) as f32).clamp(0.0,1.0)*0.85).round() as u32;
    (a<<24)|0x00dae2ea
}

/// Validate all lengths before writing. Caller owns separate buffers; no allocation.
pub fn fill_frame(mask:&[u32],width:usize,height:usize,frame:i32,out:&mut [u32])->Result<(),Error>{
    if width==0||height==0||width>MAX_WIDTH||height>MAX_HEIGHT{return Err(Error::Dimensions);}
    let n=width*height;
    if mask.len()!=n{return Err(Error::InputLength);}
    if out.len()!=n{return Err(Error::OutputLength);}
    for y in 0..height {
        let v=(y as f32+0.5)/height as f32;
        for x in 0..width {
            let k=y*width+x;
            out[k]=pixel(mask[k],(x as f32+0.5)/width as f32,v,frame);
        }
    }
    Ok(())
}

#[cfg(test)]
mod tests{
    use super::*;
    #[test] fn invalid_does_not_mutate(){
        let mut out=[7;4];
        assert_eq!(fill_frame(&[0;4],321,1,0,&mut out),Err(Error::Dimensions));
        assert_eq!(fill_frame(&[0;3],2,2,0,&mut out),Err(Error::InputLength));
        assert_eq!(fill_frame(&[0;4],2,2,0,&mut out[..3]),Err(Error::OutputLength));
        assert_eq!(out,[7;4]);
    }
    #[test] fn transparent_and_periodic(){
        let mask=[0,0x00ff0000,0xff800000,0xffff0000];
        let mut out=[0;4];let mut repeat=[0;4];
        for frame in -8..16 {
            fill_frame(&mask,2,2,frame,&mut out).unwrap();
            fill_frame(&mask,2,2,frame+8,&mut repeat).unwrap();
            assert_eq!(out,repeat);
            assert_eq!(&out[..2],&[0,0]);
            assert!(out[2]>>24<=109);
            assert!(out[3]>>24<=217);
        }
    }
}
