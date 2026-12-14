//! Experimental C ABI only. The underlying compute crate remains entirely safe Rust.
#![deny(unsafe_op_in_unsafe_fn)]
use mytv_compute_prototype::{dimensions,half_box_rgba};
use std::{panic::{catch_unwind,AssertUnwindSafe},slice};

/// 0 = success, 1 = invalid dimensions/buffers, 2 = caught panic.
///
/// # Safety
/// Caller must supply initialized, live, nonoverlapping allocations for the exact lengths,
/// with exclusive write access to output and no concurrent access during this call.
/// No pointers are retained; range checks cannot establish allocation provenance.
#[no_mangle]
pub unsafe extern "C" fn mytv_half_box(input:*const u8,input_len:usize,width:u32,height:u32,
    output:*mut u8,output_len:usize)->i32{
    let Ok((_,_,src,dst))=dimensions(width as usize,height as usize) else{return 1};
    if input.is_null()||output.is_null()||input_len!=src||output_len!=dst{return 1;}
    let a=input as usize;let b=output as usize;
    let Some(a_end)=a.checked_add(src) else{return 1};
    let Some(b_end)=b.checked_add(dst) else{return 1};
    if a<b_end&&b<a_end{return 1;}
    match catch_unwind(AssertUnwindSafe(||{
        // SAFETY: caller guarantees allocation validity/exclusivity; exact bounded lengths
        // and nonoverlap checked above. u8 has no additional alignment requirement.
        let source=unsafe{slice::from_raw_parts(input,src)};
        let target=unsafe{slice::from_raw_parts_mut(output,dst)};
        half_box_rgba(source,width as usize,height as usize,target)
    })){
        Ok(Ok(()))=>0,
        Ok(Err(_))=>1,
        Err(_)=>2,
    }
}

#[cfg(test)]
mod tests{
    use super::*;
    #[test] fn valid_and_invalid_length(){
        let input=[0u8,0,0,0,40,20,10,40,100,60,30,100,200,100,50,200];
        let mut out=[7u8;4];
        // SAFETY: owned distinct arrays, valid allocations.
        unsafe{
            assert_eq!(1,mytv_half_box(input.as_ptr(),15,2,2,out.as_mut_ptr(),4));
            assert_eq!([7;4],out);
            assert_eq!(0,mytv_half_box(input.as_ptr(),16,2,2,out.as_mut_ptr(),4));
        }
        assert_eq!([85,45,23,85],out);
    }
    #[test] fn rejects_alias_and_null_before_creating_slices(){
        let mut bytes=[7u8;16];let p=bytes.as_mut_ptr();
        // Intentional invalid argument tests; validation returns before any dereference.
        unsafe{
            assert_eq!(1,mytv_half_box(p,16,2,2,p.add(4),4));
            assert_eq!(1,mytv_half_box(std::ptr::null(),16,2,2,p,4));
        }
        assert_eq!([7;16],bytes);
    }
}


/// Bounded native seasonal band. Both pointers refer to disjoint aligned u32 buffers.
/// # Safety
/// Caller owns live initialized buffers of the indicated lengths and exclusive access to pixels.
/// No pointers are retained. The private Java session copies back only on success.
#[no_mangle]
pub unsafe extern "C" fn mytv_season_band(pixels:*mut u32,mask:*const u32,len:usize,
    profile:u32,season:u32,width:u32,height:u32,start:u32,rows:u32)->i32{
    use mytv_compute_prototype::season::{Scene,grade_row};
    let scene=match profile{0=>Scene::Lake,1=>Scene::City,2=>Scene::Coast,3=>Scene::Window,_=>return 1};
    if !(1..=4).contains(&season)||width==0||width>1600||height==0||height>900||
        rows==0||rows>8||start.checked_add(rows).filter(|v|*v<=height).is_none()||
        len!=width as usize*rows as usize||pixels.is_null()||mask.is_null(){return 1;}
    let a=pixels as usize;let b=mask as usize;
    if a%4!=0||b%4!=0{return 1;}
    let Some(a_end)=a.checked_add(len*4) else{return 1};
    let Some(b_end)=b.checked_add(len*4) else{return 1};
    if a<b_end&&b<a_end{return 1;}
    match catch_unwind(AssertUnwindSafe(||{
        // SAFETY: caller provides valid disjoint aligned allocations; bounded lengths checked.
        let source=unsafe{slice::from_raw_parts_mut(pixels,len)};
        let weights=unsafe{slice::from_raw_parts(mask,len)};
        for (i,(row,m)) in source.chunks_exact_mut(width as usize).zip(weights.chunks_exact(width as usize)).enumerate(){
            grade_row(scene,season as u8,width as usize,height as usize,start as usize+i,row,m)?;
        }
        Ok::<(),mytv_compute_prototype::Error>(())
    })){Ok(Ok(()))=>0,Ok(Err(_))=>1,Err(_)=>2}
}

#[cfg(test)]
mod season_boundary_tests{
    use super::*;
    #[test] fn valid_band_and_invalid_arguments(){
        let mut pixels=[0xff336633u32;12];let mask=[0xffff0000u32;12];
        unsafe{
            assert_eq!(mytv_season_band(pixels.as_mut_ptr(),mask.as_ptr(),12,3,1,4,10,9,3),1);
            assert_eq!(pixels,[0xff336633;12]);
            assert_eq!(mytv_season_band(pixels.as_mut_ptr(),pixels.as_ptr(),12,3,1,4,10,2,3),1);
            assert_eq!(pixels,[0xff336633;12]);
            assert_eq!(mytv_season_band(pixels.as_mut_ptr(),mask.as_ptr(),12,3,1,4,10,2,3),0);
        }
        assert_eq!(pixels,[0xff3f812b;12]);
    }
}


/// Cloud-frame boundary. Caller guarantees initialized disjoint aligned allocations,
/// with exclusive output access during the call. No retained pointers.
/// # Safety
/// Both allocations must remain live for len u32 elements throughout the call.
#[no_mangle]
pub unsafe extern "C" fn mytv_sky_frame(mask:*const u32,out:*mut u32,len:usize,
    width:u32,height:u32,frame:i32)->i32{
    use mytv_compute_prototype::sky::fill_frame;
    if width==0||width>320||height==0||height>180||!(0..8).contains(&frame)||
        len!=width as usize*height as usize||mask.is_null()||out.is_null(){return 1;}
    let a=mask as usize;let b=out as usize;
    if a%4!=0||b%4!=0{return 1;}
    let Some(a_end)=a.checked_add(len*4) else{return 1};
    let Some(b_end)=b.checked_add(len*4) else{return 1};
    if a<b_end&&b<a_end{return 1;}
    match catch_unwind(AssertUnwindSafe(||{
        // SAFETY: caller provides live disjoint buffers; checked bounds/alignment above.
        let source=unsafe{slice::from_raw_parts(mask,len)};
        let target=unsafe{slice::from_raw_parts_mut(out,len)};
        fill_frame(source,width as usize,height as usize,frame,target)
    })){Ok(Ok(()))=>0,Ok(Err(_))=>1,Err(_)=>2}
}

#[cfg(test)]
mod sky_boundary_tests{
    use super::*;
    #[test] fn sky_rejects_bad_buffers_and_matches_core(){
        let mask=[0,0x00ff0000,0xff800000,0xffff0000];let mut out=[7u32;4];
        unsafe{
            assert_eq!(mytv_sky_frame(mask.as_ptr(),out.as_mut_ptr(),3,2,2,0),1);
            assert_eq!(mytv_sky_frame(out.as_ptr(),out.as_mut_ptr(),4,2,2,0),1);
            assert_eq!(mytv_sky_frame(mask.as_ptr(),out.as_mut_ptr(),4,2,2,8),1);
            assert_eq!(out,[7;4]);
            assert_eq!(mytv_sky_frame(mask.as_ptr(),out.as_mut_ptr(),4,2,2,0),0);
        }
        let mut expected=[0;4];
        mytv_compute_prototype::sky::fill_frame(&mask,2,2,0,&mut expected).unwrap();
        assert_eq!(out,expected);
    }
}
