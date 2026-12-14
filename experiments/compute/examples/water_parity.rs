use mytv_compute_prototype::water::{mesh,Profile};
use std::io::{self,Write,BufWriter};
fn main()->io::Result<()>{
    let mut out=BufWriter::new(io::stdout().lock());
    for p in [Profile::Lake,Profile::City,Profile::Coast]{
        for (c,r) in [(12usize,8usize),(24,16),(32,24)]{
            for i in 0..32{
                let mut a=vec![0.0;2*(c+1)*(r+1)];
                mesh(p,c,r,i as f32*19.25,(i%9) as f32/8.0,&mut a).unwrap();
                for v in a{out.write_all(&v.to_be_bytes())?;}
            }
        }
    }
    out.flush()
}
