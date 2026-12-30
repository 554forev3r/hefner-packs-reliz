package texmenu;

/** Smooth continuous, bounded scroll for the category list, independent of item pages. */
final class SidebarScroll {
    static final int ROW=30;
    private final int count, viewport;
    private float offset,target;
    private long lastFrame;
    SidebarScroll(int count,int viewport,int selected){
        this.count=count;this.viewport=viewport;
        if(selected*ROW+ROW>viewport)target=offset=clamp(selected*ROW+ROW-viewport);
    }
    int max(){return Math.max(0,count*ROW-viewport);}
    private float clamp(float value){return Math.max(0,Math.min(max(),value));}
    void scroll(double wheel){if(Double.isFinite(wheel))target=clamp(target-(float)wheel*ROW*1.35f);}
    void frame(){
        long now=System.nanoTime();
        float dt=lastFrame==0?.016f:Math.max(.001f,Math.min(.1f,(now-lastFrame)/1_000_000_000f));
        lastFrame=now;
        offset+=(target-offset)*(1f-(float)Math.exp(-dt*17f));
        if(Math.abs(target-offset)<.25f)offset=target;
    }
    int rowY(int row,int top){return top+row*ROW-Math.round(offset);}
    int hit(int y,int top){
        if(y<top||y>=top+viewport)return -1;
        int index=(y-top+Math.round(offset))/ROW;
        if(index<0||index>=count||y>=rowY(index,top)+28)return -1;
        return index;
    }
    int thumbHeight(){return max()==0?viewport:Math.max(20,viewport*viewport/(count*ROW));}
    int thumbY(int top){return max()==0?top:top+Math.round(offset/max()*(viewport-thumbHeight()));}
}
