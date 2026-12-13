package com.gathin.tvhome;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ColorSpace;
import android.graphics.Matrix;
import android.net.Uri;
import android.provider.DocumentsContract;
import androidx.documentfile.provider.DocumentFile;
import androidx.exifinterface.media.ExifInterface;
import androidx.palette.graphics.Palette;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Only the explicitly selected tree, one level, bounded reads; all calls on a worker. */
final class PhotoFolder {
    private PhotoFolder(){}
    static final class Entry {
        final Uri uri; final String name,mime;
        Entry(Uri uri,String name,String mime){this.uri=uri;this.name=name;this.mime=mime;}
    }
    static final class Picture {
        final Bitmap bitmap; final int background;
        Picture(Bitmap bitmap,int background){this.bitmap=bitmap;this.background=background;}
    }
    static List<Entry> list(Context context,Uri tree){
        List<Entry> out=new ArrayList<>();
        if(!"content".equals(tree.getScheme())||!DocumentsContract.isTreeUri(tree))return out;
        DocumentFile folder=DocumentFile.fromTreeUri(context,tree);
        if(folder==null||!folder.isDirectory())return out;
        Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(tree,DocumentsContract.getDocumentId(folder.getUri()));
        String[] columns={DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,DocumentsContract.Document.COLUMN_SIZE,DocumentsContract.Document.COLUMN_FLAGS};
        try(Cursor cursor=context.getContentResolver().query(children,columns,null,null,null)){
            int rows=0;
            while(cursor!=null&&rows++<PhotoPolicy.MAX_ROWS&&out.size()<PhotoPolicy.MAX_PHOTOS&&
                    !Thread.currentThread().isInterrupted()&&cursor.moveToNext()){
                String mime=cursor.getString(2);
                if(cursor.isNull(3)||!PhotoPolicy.accepts(mime,cursor.getLong(3))||
                    (cursor.getInt(4)&DocumentsContract.Document.FLAG_VIRTUAL_DOCUMENT)!=0)continue;
                String id=cursor.getString(0);
                if(id==null||id.isEmpty())continue;
                String name=cursor.getString(1);
                out.add(new Entry(DocumentsContract.buildDocumentUriUsingTree(tree,id),name==null?"":name,mime));
            }
        }
        out.sort(Comparator.comparing((Entry e)->e.name,String.CASE_INSENSITIVE_ORDER).thenComparing(e->e.uri.toString()));
        return out;
    }
    static Picture decode(ContentResolver resolver,Entry entry,int width,int height,boolean lite){
        Bitmap bitmap=null;
        try{
            int orientation=1;
            if("image/jpeg".equals(entry.mime)){
                try(InputStream input=open(resolver,entry.uri)){
                    orientation=new ExifInterface(input).getAttributeInt(ExifInterface.TAG_ORIENTATION,1);
                }catch(IOException|RuntimeException ignored){orientation=1;}
            }
            BitmapFactory.Options options=new BitmapFactory.Options();
            options.inJustDecodeBounds=true;
            try(InputStream input=open(resolver,entry.uri)){BitmapFactory.decodeStream(input,null,options);}
            if(!PhotoPolicy.accepts(options.outMimeType,1))return null;
            int sample=PhotoPolicy.sample(options.outWidth,options.outHeight,width,height,orientation);
            if(sample==0||Thread.currentThread().isInterrupted())return null;
            options.inJustDecodeBounds=false;
            options.inSampleSize=sample;
            options.inPreferredConfig=lite?Bitmap.Config.RGB_565:Bitmap.Config.ARGB_8888;
            options.inPreferredColorSpace=ColorSpace.get(ColorSpace.Named.SRGB);
            try(InputStream input=open(resolver,entry.uri)){bitmap=BitmapFactory.decodeStream(input,null,options);}
            if(bitmap==null)return null;
            // Recheck actual decoded bounds: a document provider can change between the two reads.
            if(PhotoPolicy.sample(bitmap.getWidth(),bitmap.getHeight(),width,height,orientation)!=1){bitmap.recycle();return null;}
            Matrix matrix=new Matrix();
            switch(orientation){
                case 2: matrix.setScale(-1,1);break;
                case 3: matrix.setRotate(180);break;
                case 4: matrix.setScale(1,-1);break;
                case 5: matrix.setRotate(90);matrix.postScale(-1,1);break;
                case 6: matrix.setRotate(90);break;
                case 7: matrix.setRotate(-90);matrix.postScale(-1,1);break;
                case 8: matrix.setRotate(-90);break;
                default:break;
            }
            if(!matrix.isIdentity()){
                Bitmap oriented=Bitmap.createBitmap(bitmap,0,0,bitmap.getWidth(),bitmap.getHeight(),matrix,true);
                if(oriented!=bitmap){bitmap.recycle();bitmap=oriented;}
            }
            int color=0xff000000;
            // Lite keeps black bars; normal mode derives a subdued accent from a tiny sample.
            if(!lite)try{
                color=PhotoPolicy.background(Palette.from(bitmap).maximumColorCount(8).resizeBitmapArea(4096).generate().getDominantColor(0xff000000));
            }catch(RuntimeException ignored){}
            return new Picture(bitmap,color);
        }catch(IOException|RuntimeException|OutOfMemoryError error){
            if(bitmap!=null&&!bitmap.isRecycled())bitmap.recycle();
            return null;
        }
    }
    private static InputStream open(ContentResolver resolver,Uri uri)throws IOException{
        InputStream input=resolver.openInputStream(uri);
        if(input==null)throw new IOException("Unavailable photo");
        return new FilterInputStream(input){
            long remaining=PhotoPolicy.MAX_BYTES;
            @Override public int read()throws IOException{
                if(remaining==0){if(in.read()==-1)return -1;throw new IOException("Photo too large");}
                int value=in.read();if(value!=-1)remaining--;return value;
            }
            @Override public int read(byte[] b,int off,int len)throws IOException{
                if(len==0)return 0;
                if(remaining==0)return read()==-1?-1:0;
                int count=in.read(b,off,(int)Math.min(remaining,len));if(count>0)remaining-=count;return count;
            }
            @Override public long skip(long n)throws IOException{long skipped=in.skip(Math.min(Math.max(0,n),remaining));remaining-=skipped;return skipped;}
            @Override public int available()throws IOException{return (int)Math.min(remaining,in.available());}
            @Override public boolean markSupported(){return false;}
            @Override public void mark(int limit){}
            @Override public void reset()throws IOException{throw new IOException("No reset");}
        };
    }
}
