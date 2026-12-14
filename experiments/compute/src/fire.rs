//! Host-only bounded fire particle experiment matching the Java batch.
use crate::Error;
use std::f64::consts::PI;
fn unit(v:f32)->f32{if v.is_finite(){v.clamp(0.0,1.0)}else{0.0}}
fn phase(t:f32)->f64{if t.is_finite(){((f64::from(t)%600.0)+600.0)%600.0}else{0.0}}
fn wave(t:f64,cycles:i32,offset:f32)->f32{(2.0*PI*t*f64::from(cycles)/600.0+f64::from(offset)).sin() as f32}
/// Four floats per spark: x, y, opacity, radius. No kernel allocation.
pub fn sparks(x:&[f32],y:&[f32],size:&[f32],n:usize,time:f32,out:&mut [f32])->Result<(),Error>{
    if n>32{return Err(Error::Dimensions);}
    if x.len()<n||y.len()<n||size.len()<n{return Err(Error::InputLength);}
    if out.len()!=4*n{return Err(Error::OutputLength);}
    let p=phase(time);
    for i in 0..n{
        let sx=unit(x[i]);let sy=unit(y[i]);let s=unit(size[i]/1.6);
        let q=p*(67+i%5) as f64/600.0+f64::from(sy);
        let t=(q-q.floor()) as f32;
        let rise=t+0.22*t*(1.0-t);
        let a=unit(t*18.0);
        let a=a*a*(3.0-2.0*a)*(1.0-t)*(1.0-t);
        let drift=(0.008+0.045*t)*wave(p,29+(i%7) as i32,sx*6.0)+0.012*t*wave(p,43+(i%3) as i32,sy*9.0);
        let k=4*i;
        out[k]=(0.12+sx*0.76+drift).clamp(0.02,0.98);
        out[k+1]=0.88-rise*(0.42+0.23*s);
        out[k+2]=a;
        out[k+3]=(0.0015+0.002*s)*(1.0-0.3*t);
    }
    Ok(())
}
pub fn ember(time:f32,index:i32,seed:f32)->f32{
    let p=phase(time);let s=unit(seed);
    unit(0.52+0.30*wave(p,29+index.rem_euclid(7),s*9.0)
         +0.17*wave(p,53+index.rem_euclid(5),s*17.0))
}
#[cfg(test)]
mod tests{
    use super::*;
    #[test] fn rejects_without_mutation(){
        let mut out=[7.0;4];
        assert_eq!(sparks(&[0.0],&[],&[1.0],1,0.0,&mut out),Err(Error::InputLength));
        assert_eq!(sparks(&[0.0],&[0.0],&[1.0],1,0.0,&mut out[..3]),Err(Error::OutputLength));
        assert_eq!(out,[7.0;4]);
    }
    #[test] fn bounded_and_periodic(){
        let x=[0.1,0.5,0.9];let y=[0.2,0.4,0.6];let s=[0.6,1.0,1.6];let mut a=[0.0;12];let mut b=[0.0;12];
        for i in 0..=6000 {
            let time=i as f32*0.1;
            sparks(&x,&y,&s,3,time,&mut a).unwrap();
            for p in a.chunks_exact(4){
                assert!((0.02..=0.98).contains(&p[0]));
                assert!((0.229999..=0.88).contains(&p[1]));
                assert!((0.0..=1.0).contains(&p[2]));
                assert!((0.001..=0.004).contains(&p[3]));
            }
            assert!((0.0..=1.0).contains(&ember(time,2,0.5)));
        }
        sparks(&x,&y,&s,3,19.0,&mut a).unwrap();
        sparks(&x,&y,&s,3,619.0,&mut b).unwrap();
        assert_eq!(a,b);
    }
}
