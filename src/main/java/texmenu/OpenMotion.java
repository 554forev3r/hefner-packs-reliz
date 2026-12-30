package texmenu;

/** Short animation on every opening; never delays the catalog for a splash screen. */
final class OpenMotion {
    static final long DURATION=380_000_000L;
    private long started=-1;
    void beginFrame(){if(started<0)started=System.nanoTime();}
    float progress(){
        if(started<0)return 0f;
        return Math.min(1f,Math.max(0f,(System.nanoTime()-started)/(float)DURATION));
    }
    float eased(){float t=1f-progress();return 1f-t*t*t;}
    float scale(){return .94f+.06f*eased();}
    float lift(){return 25f*(1f-eased());}
    boolean ready(){return progress()>=1f;}
}
