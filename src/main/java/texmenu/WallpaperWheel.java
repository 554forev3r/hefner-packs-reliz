package texmenu;

/** Independent state for the two radial pickers. Position zero is the vanilla option. */
final class WallpaperWheel {
    private static final int COLS=3, ROWS=4;
    private int count=1,target,gridStart;
    private double position;
    private long lastFrame;
    void reset(int variants,int selected){
        count=Math.max(1,variants);target=Math.floorMod(selected,count);position=target;
        gridStart=0;lastFrame=0;reveal();
    }
    int count(){return count;}
    int selected(){return Math.floorMod(target,count);}
    int gridStart(){return gridStart;}
    void select(int card,boolean reveal){
        int desired=Math.floorMod(card,count);
        int step=Math.floorMod(desired-selected(),count);
        if(step>count/2)step-=count;
        target+=step;
        if(reveal)reveal();
    }
    int ringCard(int offset){return Math.floorMod(target+offset,count);}
    double angle(int offset){
        return (offset+target-position)*2*Math.PI/Math.min(10,count);
    }
    void frame(){
        long now=System.nanoTime();
        double dt=lastFrame==0?.016:Math.min(.1,Math.max(.001,(now-lastFrame)*1e-9));
        lastFrame=now;
        position+=(target-position)*(1-Math.exp(-dt*16));
        if(Math.abs(target-position)<.001)position=target;
    }
    private int maxStart(){return Math.max(0,((count+COLS-1)/COLS-ROWS)*COLS);}
    private void reveal(){
        int sel=selected();
        if(sel<gridStart)gridStart=(sel/COLS)*COLS;
        if(sel>=gridStart+COLS*ROWS)gridStart=(sel/COLS-ROWS+1)*COLS;
        gridStart=Math.max(0,Math.min(maxStart(),gridStart));
    }
    void scrollGrid(int direction){gridStart=Math.max(0,Math.min(maxStart(),gridStart+COLS*direction));}
}
