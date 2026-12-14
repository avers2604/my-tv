package com.gathin.tvhome;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** Edit a private, never-displayed frame in place. Never publish a partial grade. */
final class PhotoGradeTransaction {
    private PhotoGradeTransaction(){}
    static <T> T apply(T frame,Consumer<T> edit,Consumer<T> discard,Supplier<T> restore){
        try{
            edit.accept(frame);
            return frame;
        }catch(RuntimeException|OutOfMemoryError failed){
            // Release the partial frame before allocating a clean replacement.
            try{discard.accept(frame);}catch(RuntimeException|OutOfMemoryError unavailable){return null;}
            try{return restore.get();}catch(RuntimeException|OutOfMemoryError unavailable){return null;}
        }
    }
}
