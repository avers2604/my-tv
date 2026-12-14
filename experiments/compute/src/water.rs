//! Host-only bounded mesh deformation matching the Java photo-water profile.
use crate::Error;
use std::f64::consts::PI;
#[derive(Clone,Copy,Debug)] pub enum Profile {Lake,City,Coast}
fn unit(v:f32)->f32{if v.is_finite(){v.clamp(0.0,1.0)}else{0.0}}
fn smooth(v:f32)->f32{let v=unit(v);v*v*(3.0-2.0*v)}
fn envelope(p:Profile,x:f32,y:f32)->f32{
    match p{
        Profile::City=>smooth(x/0.12)*smooth((1.0-x)/0.12)*smooth((y-0.66)/0.12)*smooth((1.0-y)/0.10),
        Profile::Coast=>smooth((x-0.48)/0.09)*smooth((0.80-x)/0.09)*smooth((y-0.54)/0.07)*smooth((0.68-y)/0.05),
        Profile::Lake=>smooth((x-0.32)/0.12)*smooth((1.0-x)/0.1)*smooth((y-0.60)/0.13)*smooth((1.0-y)/0.10)
    }
}
pub fn mesh(p:Profile,columns:usize,rows:usize,phase:f32,strength:f32,vertices:&mut [f32])->Result<(),Error>{
    if !(2..=32).contains(&columns)||!(2..=24).contains(&rows){return Err(Error::Dimensions);}
    if vertices.len()!=2*(columns+1)*(rows+1){return Err(Error::OutputLength);}
    let phase=if phase.is_finite(){phase}else{0.0};
    let strength=unit(strength);
    let time=2.0*PI*f64::from(phase%600.0)/600.0;
    let amp=match p{Profile::Lake=>0.012,Profile::City=>0.009,Profile::Coast=>0.016};
    let mut k=0;
    for j in 0..=rows{for i in 0..=columns{
        let x=i as f32/columns as f32;let y=j as f32/rows as f32;
        let weight=strength*envelope(p,x,y);
        let wave=0.58*(f64::from(66.0*y+13.0*x)+time*96.0).sin()
            +0.28*(f64::from(109.0*y-9.0*x)-time*137.0).sin()
            +0.14*(f64::from(157.0*y+21.0*x)+time*181.0).sin();
        vertices[k]=x+amp*weight*wave as f32;
        vertices[k+1]=match p{
            Profile::Coast=>y+0.004*weight*(f64::from(52.0*y+8.0*x)-time*83.0).sin() as f32,
            _=>y
        };
        k+=2;
    }}
    Ok(())
}
#[cfg(test)]
mod tests{
    use super::*;
    #[test] fn invalid_mesh_is_unchanged(){
        let mut v=[7.0;18];
        assert_eq!(mesh(Profile::Lake,33,2,0.0,1.0,&mut v),Err(Error::Dimensions));
        assert_eq!(mesh(Profile::Lake,2,2,0.0,1.0,&mut v[..17]),Err(Error::OutputLength));
        assert_eq!(v,[7.0;18]);
    }
    #[test] fn limits_and_loop(){
        for p in [Profile::Lake,Profile::City,Profile::Coast]{
            let mut a=[0.0;850];let mut b=[0.0;850];
            mesh(p,24,16,19.0,1.0,&mut a).unwrap();
            mesh(p,24,16,619.0,1.0,&mut b).unwrap();
            assert_eq!(a,b);
            for j in 0..=16{for i in 0..=24{
                let k=2*(j*25+i);let x=i as f32/24.0;let y=j as f32/16.0;
                assert!((a[k]-x).abs()<=0.0161&&(a[k+1]-y).abs()<=0.0041);
                if envelope(p,x,y)==0.0{assert_eq!(a[k],x);assert_eq!(a[k+1],y);}
            }}
        }
    }
}
