package texmenu;

import java.util.ArrayList;
import java.util.List;

/** Shared catalog layout and smooth scroll position for both menu themes.
 * Each group keeps its own stable slot and selection. Rendering and hit-testing
 * use the same coordinates, including the rounded animated scroll offset. */
final class CatalogScroll {
    static final int HEADER=22, GAP=8, NOTE=14;
    record Group(int slot,int top,int count,int bodyHeight,boolean note) {
        int cardTop(int index,int rowStep,int columns){return top+HEADER+(index/columns)*rowStep;}
        int noteTop(){return top+HEADER+bodyHeight;}
    }
    record Hit(int slot,int index) {}
    private final int viewport,baseW,baseH,colGap,rowGap,contentWidth;
    private int cardW,cardH,colStep,rowStep,columns;
    private float offset,target;
    private long lastFrame;
    private int tab=-1,total,totalCount;
    private List<Group> groups=List.of();
    CatalogScroll(int viewport,int baseW,int baseH,int colGap,int rowGap,int contentWidth){
        this.viewport=viewport;this.baseW=baseW;this.baseH=baseH;this.colGap=colGap;this.rowGap=rowGap;this.contentWidth=contentWidth;
        metrics();
    }
    private void metrics(){
        cardW=Math.round(baseW*UiSettings.cardSize/100f);
        cardH=Math.round(baseH*UiSettings.cardSize/100f);
        colStep=cardW+colGap;rowStep=cardH+rowGap;
        columns=Math.max(1,(contentWidth+colGap)/colStep);
    }
    int cardW(){return cardW;} int cardH(){return cardH;}
    int colStep(){return colStep;} int rowStep(){return rowStep;} int columns(){return columns;}
    int cardTop(Group group,int index){return group.cardTop(index,rowStep,columns);}

    void reset(int tab){this.tab=-1;offset=target=0;lastFrame=0;layout(tab);}
    void layout(int currentTab){
        if(tab!=currentTab){tab=currentTab;offset=target=0;lastFrame=0;}
        int previousColumns=columns, previousRowStep=rowStep;
        metrics();
        if(columns!=previousColumns||rowStep!=previousRowStep){offset=target=0;}
        int y=0,countAll=0;
        List<Group> next=new ArrayList<>();
        for(int slot:Catalog.TAB_SLOTS[tab]){
            int count=Skins.count(slot);
            boolean note=false;
            for(int i=0;i<count;i++)if(VariantPreview.modelOnly(slot,i)){note=true;break;}
            int body=count==0?20:((count+columns-1)/columns)*rowStep;
            next.add(new Group(slot,y,count,body,note));
            y+=HEADER+body+(note?NOTE:0)+GAP;
            countAll+=count;
        }
        groups=List.copyOf(next);total=Math.max(0,y-GAP);totalCount=countAll;
        offset=clamp(offset);target=clamp(target);
    }
    void jump(int tab,int slot){layout(tab);for(Group g:groups)if(g.slot()==slot){target=clamp(g.top());offset=target;break;}}
    int max(){return Math.max(0,total-viewport);}
    private float clamp(float value){return Math.max(0,Math.min(max(),value));}
    void wheel(int tab,double delta){layout(tab);if(Double.isFinite(delta))target=clamp(target-(float)delta*rowStep*.9f);}
    void frame(int tab){
        layout(tab);
        long now=System.nanoTime();
        float dt=lastFrame==0?.016f:Math.max(.001f,Math.min(.1f,(now-lastFrame)/1_000_000_000f));
        lastFrame=now;
        offset+=(target-offset)*(1f-(float)Math.exp(-dt*18f));
        if(Math.abs(target-offset)<.25f)offset=target;
    }
    int position(){return Math.round(offset);}
    int y(int screenTop,int contentY){return screenTop+contentY-position();}
    List<Group> groups(){return groups;}
    int count(){return totalCount;}
    int thumbHeight(){return max()==0?viewport:Math.max(20,viewport*viewport/total);}
    int thumbY(int top){return max()==0?top:top+Math.round(offset/max()*(viewport-thumbHeight()));}
    boolean visible(int y,int height,int top){return y+height>top&&y<top+viewport;}
    Hit hit(int tab,int x,int y,int screenTop,int left,int resetX,int resetW){
        layout(tab);
        if(y<screenTop||y>=screenTop+viewport)return null;
        int contentY=y-screenTop+position();
        for(Group group:groups){
            if(x>=resetX&&x<resetX+resetW&&contentY>=group.top()+1&&contentY<group.top()+18)
                return new Hit(group.slot(),-1);
            for(int i=0;i<group.count();i++){
                int tx=left+(i%columns)*colStep, ty=cardTop(group,i);
                if(x>=tx&&x<tx+cardW&&contentY>=ty&&contentY<ty+cardH)return new Hit(group.slot(),i);
            }
        }
        return null;
    }
}
