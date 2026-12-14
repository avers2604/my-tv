//! Host-only candidate for the existing Android PhotoSeasonPixels path.
//! ARGB words have the same meaning as Bitmap.getPixels(), not raw premultiplied bytes.
use crate::{Error, MAX_PIXELS, MAX_SIDE};

#[derive(Clone, Copy, Debug)]
pub enum Scene { Lake, City, Coast, Window }

fn protected(scene: Scene, x: f32, y: f32) -> bool {
    if x <= 0.015 || x >= 0.985 || y <= 0.015 || y >= 0.985 { return true; }
    match scene {
        Scene::Lake => x >= 0.27 && y >= 0.53,
        Scene::City => y >= 0.59,
        Scene::Coast => x >= 0.40 && x <= 0.88 && y >= 0.46 && y <= 0.76,
        Scene::Window => false,
    }
}
fn clamp(x: i32) -> i32 { x.clamp(0, 255) }
fn mix(a: i32, b: i32, w: i32) -> i32 { (a * (255-w) + b*w + 127)/255 }

fn pixel(scene: Scene, season: u8, value: u32, mask: u32, x: f32, y: f32) -> u32 {
    if !(1..=4).contains(&season) || protected(scene, x, y) { return value; }
    let a = (mask >> 24) as i32;
    let veg = ((mask >> 16) & 255) as i32 * a / 255;
    let snow = ((mask >> 8) & 255) as i32 * a / 255;
    if veg == 0 && (snow == 0 || season != 4) { return value; }
    let (mut r, mut g, mut b) = (((value >> 16)&255) as i32, ((value >> 8)&255) as i32, (value&255) as i32);
    let l = (54*r + 183*g + 19*b)/256;
    let (rr, gg, bb) = match season {
        1 => (clamp(r+12),clamp(g+27),clamp(b-8)),
        2 => (clamp(r-10),clamp(g+13),clamp(b-5)),
        3 => (clamp(l*135/100+32),clamp(l*87/100+8),clamp(l*42/100)),
        4 => (clamp(l+7),clamp(l+9),clamp(l+15)),
        _ => return value,
    };
    r=mix(r,rr,veg);g=mix(g,gg,veg);b=mix(b,bb,veg);
    if season == 4 && snow > 0 {
        let shade = clamp(128+l/2);
        r=mix(r,shade,snow);g=mix(g,clamp(shade+7),snow);b=mix(b,clamp(shade+15),snow);
    }
    (value&0xff000000)|((r as u32)<<16)|((g as u32)<<8)|(b as u32)
}

/// In-place row operation, no allocation. Validate the entire row before any mutation.
/// Season 0 neutral, 1 spring, 2 summer, 3 autumn, 4 winter.
pub fn grade_row(scene: Scene, season: u8, width: usize, height: usize, y: usize,
                 pixels: &mut [u32], mask: &[u32]) -> Result<(), Error> {
    if season > 4 || width == 0 || height == 0 || width > MAX_SIDE || height > MAX_SIDE ||
        y >= height || width.checked_mul(height).filter(|n| *n <= MAX_PIXELS).is_none() {
        return Err(Error::Dimensions);
    }
    if pixels.len() != width { return Err(Error::OutputLength); }
    if mask.len() != width { return Err(Error::InputLength); }
    let v=(y as f32+0.5)/height as f32;
    for (x,(dst,&m)) in pixels.iter_mut().zip(mask.iter()).enumerate() {
        *dst=pixel(scene,season,*dst,m,(x as f32+0.5)/width as f32,v);
    }
    Ok(())
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test] fn invalid_input_does_not_mutate() {
        let mut row=[0xff336633; 3]; let before=row;
        assert_eq!(grade_row(Scene::Window,4,3,3,3,&mut row,&[0xffff0000;3]),Err(Error::Dimensions));
        assert_eq!(grade_row(Scene::Window,5,3,3,1,&mut row,&[0xffff0000;3]),Err(Error::Dimensions));
        assert_eq!(grade_row(Scene::Window,1,3,3,1,&mut row,&[0;2]),Err(Error::InputLength));
        assert_eq!(grade_row(Scene::Window,1,2,3,1,&mut row,&[0;2]),Err(Error::OutputLength));
        assert_eq!(row,before);
    }
    #[test] fn neutral_mask_alpha_and_protected_water() {
        let mut row=[0x80336633;100];let before=row;
        grade_row(Scene::Lake,4,100,100,80,&mut row,&[0xffffff00;100]).unwrap();
        assert_eq!(&row[27..],&before[27..]);
        assert_ne!(row[15],before[15]);
        assert_eq!(row[15]>>24,0x80);
        let mut row=before;
        grade_row(Scene::Window,4,100,100,80,&mut row,&[0x00ffff00;100]).unwrap();
        assert_eq!(row,before);
        grade_row(Scene::Window,0,100,100,80,&mut row,&[0xffffff00;100]).unwrap();
        assert_eq!(row,before);
    }
    #[test] fn spring_and_snow_exact() {
        let mut row=[0xff336633;3];
        grade_row(Scene::Window,1,3,3,1,&mut row,&[0xffff0000;3]).unwrap();
        assert_eq!(row,[0xff3f812b;3]);
        grade_row(Scene::Window,4,3,3,1,&mut row,&[0xff00ff00;3]).unwrap();
        assert!(row.iter().all(|v| v>>24==255 && ((v>>16)&255)>128));
    }
}
