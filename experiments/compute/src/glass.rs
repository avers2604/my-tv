//! Host-only bounded glass drop batch. Output matches Java normalized fields.
use crate::Error;
use std::f64::consts::PI;
fn unit(x:f32)->f32{if x.is_finite(){x.clamp(0.0,1.0)}else{0.0}}
fn wave(t:f64,cycles:usize,offset:f32)->f32{(2.0*PI*t*cycles as f64/600.0+f64::from(offset)).sin() as f32}
pub fn fill(x:&[f32],y:&[f32],sizes:&[f32],n:usize,time:f32,rain:f32,aspect:f32,out:&mut [f32])->Result<(),Error>{
    if n>80{return Err(Error::Dimensions);}
    if x.len()<n||y.len()<n||sizes.len()<n{return Err(Error::InputLength);}
    if out.len()!=8*n{return Err(Error::OutputLength);}
    let p=if time.is_finite(){((f64::from(time)%600.0)+600.0)%600.0}else{0.0};
    let rain=unit(rain);
    let aspect=if aspect.is_finite(){aspect.clamp(0.5,3.0)}else{1.0};
    for i in 0..n{
        let sx=unit(x[i]);let sy=unit(y[i]);let s=0.6+unit(sizes[i]-0.6);
        let bead=i%3==0;
        let q=p*(23+i%9) as f64/600.0+f64::from(sy);
        let t=(q-q.floor()) as f32;
        let travel=unit(t-(0.35+0.17*(i%3) as f32)*(4.0*PI*f64::from(t)).sin() as f32/(4.0*PI) as f32);
        let density=unit((rain*1.15-i as f32/n as f32)/0.15);
        let life=unit(t.min(1.0-t)*8.0);
        let alpha=rain*density*life*life*(3.0-2.0*life);
        let mut xx=0.035+sx*0.93;
        if !bead{xx=(xx+0.002*wave(p,13,sx*6.0)).clamp(0.035,0.965);}
        let yy=0.03+(if bead{sy}else{travel})*0.94;
        let r=0.002*s*(if bead{0.75}else{1.35})*(0.82+0.18*unit(t*5.0));
        let ry=r*aspect*(if bead{1.0}else{1.15+t*0.65});
        let k=8*i;
        out[k]=xx;out[k+1]=yy;out[k+2]=r;out[k+3]=ry;out[k+4]=alpha;
        out[k+5]=(yy-ry-0.07*s*travel).max(0.025);
        out[k+6]=0.002*wave(p,7+i%4,sx*6.0)+0.002*wave(p,11+i%3,sy*8.0);
        out[k+7]=(ry*0.65).min(0.025);
    }
    Ok(())
}
#[cfg(test)]
mod tests{
    use super::*;
    #[test] fn bounds_and_static_beads(){
        let x=[0.1,0.5,0.9];let y=[0.2,0.4,0.6];let s=[0.6,1.0,1.6];
        let mut a=[0.0;24];let mut b=[0.0;24];
        for i in 0..=6000{
            fill(&x,&y,&s,3,i as f32*0.1,1.0,16.0/9.0,&mut a).unwrap();
            assert_eq!(a[0],0.035+0.93*x[0]);assert_eq!(a[1],0.03+0.94*y[0]);
            for v in a.chunks_exact(8){
                assert!((0.035..=0.965).contains(&v[0])&&(0.03..=0.97).contains(&v[1]));
                assert!(v[2]>0.0&&v[2]<=0.006&&v[3]>0.0&&v[3]<=0.04);
                assert!((0.0..=1.0).contains(&v[4])&&v[5]>=0.025&&v[5]<=v[1]);
                assert!(v[6].abs()<=0.0041&&(0.0..=0.025).contains(&v[7]));
            }
        }
        fill(&x,&y,&s,3,19.0,1.0,16.0/9.0,&mut a).unwrap();
        fill(&x,&y,&s,3,619.0,1.0,16.0/9.0,&mut b).unwrap();assert_eq!(a,b);
        fill(&x,&y,&s,3,19.0,0.0,16.0/9.0,&mut b).unwrap();
        for v in b.chunks_exact(8){assert_eq!(v[4],0.0);}
    }
    #[test] fn rejected_buffer_unchanged(){
        let mut a=[7.0;8];
        assert_eq!(fill(&[0.0],&[],&[1.0],1,0.0,1.0,1.0,&mut a),Err(Error::InputLength));
        assert_eq!(fill(&[0.0],&[0.0],&[1.0],1,0.0,1.0,1.0,&mut a[..7]),Err(Error::OutputLength));
        assert_eq!(a,[7.0;8]);
    }
}
