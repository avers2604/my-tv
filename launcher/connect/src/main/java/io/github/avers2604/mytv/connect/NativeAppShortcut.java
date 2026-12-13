package io.github.avers2604.mytv.connect;

import java.util.*;

/** Locally curated shortcuts, not a remote inventory. Only package IDs, never arbitrary URIs. */
final class NativeAppShortcut {
    static final int LIMIT=12;
    final String name,pkg;
    private NativeAppShortcut(String name,String pkg){this.name=name;this.pkg=pkg;}
    static boolean validPackage(String pkg){
        return pkg!=null&&pkg.length()<=255&&pkg.matches("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+");
    }
    static NativeAppShortcut of(String name,String pkg){
        if(name==null||!validPackage(pkg))return null;
        String cleaned=name.trim();
        if(cleaned.isEmpty()||cleaned.length()>40||cleaned.contains("|")||
            cleaned.matches("(?s).*[\\p{C}\\p{Zl}\\p{Zp}].*"))return null;
        return new NativeAppShortcut(cleaned,pkg);
    }
    String encode(){return pkg+"|"+name;}
    static NativeAppShortcut decode(String raw){
        if(raw==null||raw.length()>296)return null;
        int split=raw.indexOf('|');
        return split<0?null:of(raw.substring(split+1),raw.substring(0,split));
    }
    static String link(String pkg){return validPackage(pkg)?"market://launch?id="+pkg:null;}
    static List<NativeAppShortcut> read(Set<String> values){
        List<NativeAppShortcut> list=new ArrayList<>();
        if(values==null)return list;
        List<String> sorted=new ArrayList<>(values);Collections.sort(sorted);
        Set<String> seen=new HashSet<>();
        for(String raw:sorted){
            NativeAppShortcut item=decode(raw);
            if(item!=null&&seen.add(item.pkg)&&list.size()<LIMIT)list.add(item);
        }
        list.sort(Comparator.comparing((NativeAppShortcut item)->item.name,String.CASE_INSENSITIVE_ORDER).thenComparing(item->item.pkg));
        return list;
    }
    static Set<String> update(List<NativeAppShortcut> list,NativeAppShortcut item){
        if(item==null)return null;
        Set<String> result=remove(list,item.pkg);
        if(result.size()>=LIMIT)return null;
        result.add(item.encode());return result;
    }
    static Set<String> remove(List<NativeAppShortcut> list,String pkg){
        Set<String> result=new LinkedHashSet<>();
        for(NativeAppShortcut item:list)if(!item.pkg.equals(pkg))result.add(item.encode());
        return result;
    }
}
