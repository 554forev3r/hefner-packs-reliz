package texmenu;

import java.util.ArrayList;
import java.util.List;

/** Ordered visible variants, independent of permanent resource IDs.
 * Gaps are intentional: removed cosmetics must not shift saved selections or colors. */
final class VariantIndex {
    private record Entry(int id,String name){}
    private final List<List<Entry>> slots;

    VariantIndex(String text,int slotCount){
        List<List<Entry>> result=new ArrayList<>();
        for(int i=0;i<slotCount;i++)result.add(new ArrayList<>());
        for(String line:text.split("\\R")){
            if(line.isBlank())continue;
            String[] p=line.trim().split("\\|",3);
            if(p.length!=3)throw new IllegalStateException("Invalid variant entry: "+line);
            int slot=Integer.parseInt(p[0]), id=Integer.parseInt(p[1]);
            if(slot<0||slot>=slotCount||id<0||p[2].isBlank())
                throw new IllegalStateException("Invalid variant entry: "+line);
            List<Entry> entries=result.get(slot);
            if(!entries.isEmpty()&&id<=entries.getLast().id())
                throw new IllegalStateException("Duplicate or out-of-order variant: "+line);
            entries.add(new Entry(id,p[2]));
        }
        slots=result.stream().map(List::copyOf).toList();
    }

    int count(int slot,int hiddenId){
        List<Entry> entries=slots.get(slot);
        for(Entry e:entries)if(e.id()==hiddenId)return entries.size()-1;
        return entries.size();
    }

    private Entry visibleEntry(int slot,int index,int hiddenId){
        if(index<0)return null;
        for(Entry e:slots.get(slot)){
            if(e.id()==hiddenId)continue;
            if(index--==0)return e;
        }
        return null;
    }

    int resourceId(int slot,int index,int hiddenId){
        Entry e=visibleEntry(slot,index,hiddenId);
        return e==null?-1:e.id();
    }

    int visibleIndex(int slot,int resourceId,int hiddenId){
        int index=0;
        for(Entry e:slots.get(slot)){
            if(e.id()==hiddenId)continue;
            if(e.id()==resourceId)return index;
            index++;
        }
        return -1;
    }

    String name(int slot,int index,int hiddenId){
        Entry e=visibleEntry(slot,index,hiddenId);
        if(e==null)throw new IndexOutOfBoundsException("Invalid visible card: "+slot+" / "+index);
        return e.name();
    }
}
