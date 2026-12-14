//! Host-only weather batch experiment. No JNI or Android renderer integration.
use crate::Error;
use std::f64::consts::PI;

#[derive(Clone, Copy, Debug, PartialEq)]
pub struct Particle {pub rx:f32,pub ry:f32,pub sx:f32,pub sy:f32}

fn finite(v:f32,fallback:f32)->f32{if v.is_finite(){v}else{fallback}}
fn wrap(v:f32)->f32{
    if !v.is_finite(){return 0.0;}
    let wrapped=v-v.floor();
    if wrapped>=1.0{0.0}else{wrapped}
}
fn wave(phase:f32,cycles:usize,offset:f32)->f32{
    (2.0*PI*f64::from(phase)*cycles as f64/600.0+f64::from(offset)).sin() as f32
}

/// Validate all lengths before mutation; caller owns a fixed-size position buffer.
pub fn advance(seed:&[f32],speed:&[f32],positions:&mut [Particle],
               dt:f32,phase:f32,wind:f32,rain:bool,snow:bool)->Result<(),Error>{
    let n=seed.len();
    if n>256{return Err(Error::Dimensions);}
    if speed.len()!=n{return Err(Error::InputLength);}
    if positions.len()!=n{return Err(Error::OutputLength);}
    if !dt.is_finite()||dt<=0.0||(!rain&&!snow){return Ok(());}
    let dt=dt.min(0.25);
    let phase=finite(phase,0.0);
    let wind=finite(wind,0.0).clamp(-1.0,1.0);
    for (i,p) in positions.iter_mut().enumerate(){
        let velocity=finite(speed[i],1.0).clamp(0.5,1.5);
        if rain{
            p.rx=wrap(p.rx+dt*wind*0.18*velocity);
            p.ry=wrap(p.ry+dt*0.55*velocity);
        }
        if snow{
            let depth=[0.55f32,0.90,1.45][i%3];
            let origin=finite(seed[i],0.0).clamp(0.0,1.0);
            let drift=0.012*wave(phase,6+i%5,origin*6.0)+0.005*wave(phase,11+i%3,origin*11.0);
            p.sx=wrap(p.sx+dt*(drift+wind*0.055*depth)*velocity);
            p.sy=wrap(p.sy+dt*0.045*depth*velocity);
        }
    }
    Ok(())
}

#[cfg(test)]
mod tests{
    use super::*;
    #[test] fn no_mutation_on_invalid_buffers_or_inactive_weather(){
        let p=Particle{rx:0.1,ry:0.2,sx:0.3,sy:0.4};
        let mut out=[p;3];
        assert_eq!(advance(&[0.0;3],&[1.0;2],&mut out,0.1,0.0,0.0,true,true),Err(Error::InputLength));
        assert_eq!(advance(&[0.0;3],&[1.0;3],&mut out[..2],0.1,0.0,0.0,true,true),Err(Error::OutputLength));
        advance(&[0.0;3],&[1.0;3],&mut out,f32::NAN,0.0,0.0,true,true).unwrap();
        advance(&[0.0;3],&[1.0;3],&mut out,0.25,0.0,0.0,false,false).unwrap();
        assert_eq!(out,[p;3]);
    }
    #[test] fn subpixel_wrap(){assert_eq!(wrap(-1e-9),0.0);}
    #[test] fn depth_wrap_and_long_run(){
        let mut out=[Particle{rx:0.0,ry:0.0,sx:0.0,sy:0.0};3];
        advance(&[0.1,0.2,0.3],&[1.0;3],&mut out,0.1,0.0,0.0,false,true).unwrap();
        assert!(out[0].sy<out[1].sy&&out[1].sy<out[2].sy);
        for i in 0..6000{
            advance(&[0.1,0.2,0.3],&[1.0;3],&mut out,0.1,i as f32*0.1,if i%2==0{1.0}else{-1.0},true,true).unwrap();
            for p in out {for x in [p.rx,p.ry,p.sx,p.sy]{assert!((0.0..1.0).contains(&x));}}
        }
    }
}
