//! Host-only bounded aquarium batch, using the same normalized fields as Java.
use crate::Error;
use std::f64::consts::PI;
fn unit(v:f32)->f32{if v.is_finite(){v.clamp(0.0,1.0)}else{0.0}}
fn phase(t:f32)->f64{if t.is_finite(){((f64::from(t)%600.0)+600.0)%600.0}else{0.0}}
fn wave(t:f64,cycles:usize,offset:f32)->f32{(2.0*PI*t*cycles as f64/600.0+f64::from(offset)).sin() as f32}
fn validate(x:&[f32],y:&[f32],n:usize,out:&[f32],stride:usize)->Result<(),Error>{
    if n>64{return Err(Error::Dimensions);}
    if x.len()<n||y.len()<n{return Err(Error::InputLength);}
    if out.len()!=n*stride{return Err(Error::OutputLength);}
    Ok(())
}
pub fn fish(x:&[f32],y:&[f32],n:usize,time:f32,out:&mut [f32])->Result<(),Error>{
    validate(x,y,n,out,5)?;let p=phase(time);
    for i in 0..n{
        let sx=unit(x[i]);let sy=unit(y[i]);
        let a=2.0*PI*(p*(2+i%4) as f64/600.0+f64::from(sx));
        let facing=(2.0*a.cos() as f32).clamp(-1.0,1.0);
        let k=5*i;
        out[k]=0.5+0.37*a.sin() as f32;
        out[k+1]=0.12+sy*0.60+0.035*wave(p,9+i%4,sy*6.0);
        out[k+2]=facing*(1.5-0.5*facing*facing);
        out[k+3]=0.43*wave(p,140+i%5*18,sx*6.0);
        let a=0.5+0.5*wave(p,23,unit(out[k])*29.0);
        let b=0.5+0.5*wave(p,37,unit(out[k])*47.0+1.3);
        out[k+4]=unit((0.25+0.75*a*b)*(1.0-0.65*unit(out[k+1])));
    }
    Ok(())
}
pub fn bubbles(x:&[f32],y:&[f32],size:&[f32],n:usize,time:f32,out:&mut [f32])->Result<(),Error>{
    validate(x,y,n,out,4)?;
    if size.len()<n{return Err(Error::InputLength);}
    let p=phase(time);
    for i in 0..n{
        let sx=unit(x[i]);let sy=unit(y[i]);
        let q=p*(9+i%5) as f64/600.0+f64::from(sy);
        let t=(q-q.floor()) as f32;
        let drift=(0.004+0.016*t)*wave(p,17+i%4,sx*6.0)+0.006*t*wave(p,31+i%3,sy*7.0);
        let k=4*i;
        out[k]=unit(sx+drift);out[k+1]=1.0-t;
        out[k+2]=0.0025*(0.65+0.7*unit((size[i]-0.65)/0.7))*(0.7+0.55*t);
        out[k+3]=unit(t.min(1.0-t)*8.0);
    }
    Ok(())
}
/// Plant deformation mirrors the existing Java NaturalMotion mesh, including fixed roots.
pub fn plant_mesh(columns:usize,rows:usize,time:f32,index:i32,seed:f32,strength:f32,out:&mut [f32])->Result<(),Error>{
    if !(2..=12).contains(&columns)||!(2..=16).contains(&rows){return Err(Error::Dimensions);}
    if out.len()!=2*(columns+1)*(rows+1){return Err(Error::OutputLength);}
    let s=unit(strength);let offset=unit(seed)*6.28;
    let t=if time.is_finite(){f64::from(time)%600.0}else{0.0};
    for y in 0..=rows{for x in 0..=columns{
        let u=x as f32/columns as f32-0.5;let v=y as f32/rows as f32-1.0;let tip=-v;
        let bend=0.12*wave(t,12+index.rem_euclid(3) as usize,offset+tip*1.6)
            +0.06*wave(t,19+index.rem_euclid(4) as usize,offset+u*3.0+tip*4.0);
        let k=2*(y*(columns+1)+x);
        out[k]=u+s*tip*tip*bend;out[k+1]=v;
    }}
    Ok(())
}
#[cfg(test)]
mod tests{
    use super::*;
    #[test] fn batches_are_bounded_and_periodic(){
        let x=[0.1,0.5,0.9];let y=[0.2,0.4,0.6];let s=[0.65,1.0,1.35];
        let mut f=[0.0;15];let mut b=[0.0;12];
        for i in 0..=6000{
            fish(&x,&y,3,i as f32*0.1,&mut f).unwrap();
            bubbles(&x,&y,&s,3,i as f32*0.1,&mut b).unwrap();
            for a in f.chunks_exact(5){
                assert!((0.12..=0.88).contains(&a[0])&&(0.08..=0.78).contains(&a[1]));
                assert!(a[2].abs()<=1.0&&a[3].abs()<=0.45&&(0.0..=1.0).contains(&a[4]));
            }
            for a in b.chunks_exact(4){
                assert!((0.0..=1.0).contains(&a[0])&&(0.0..=1.0).contains(&a[1]));
                assert!(a[2]>0.0&&a[2]<0.006&&(0.0..=1.0).contains(&a[3]));
            }
        }
        let mut g=[0.0;15];fish(&x,&y,3,19.0,&mut f).unwrap();fish(&x,&y,3,619.0,&mut g).unwrap();assert_eq!(f,g);
    }
    #[test] fn plant_roots_and_invalid_buffers(){
        let mut a=[7.0;90];
        assert_eq!(plant_mesh(4,8,0.0,0,0.5,1.0,&mut a[..89]),Err(Error::OutputLength));
        assert_eq!(a,[7.0;90]);
        plant_mesh(4,8,17.0,3,0.7,1.0,&mut a).unwrap();
        for x in 0..=4{assert_eq!(a[2*(40+x)],x as f32/4.0-0.5);assert_eq!(a[2*(40+x)+1],0.0);}
    }
}
