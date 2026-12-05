import edu.group8.registration.*;
public class CoreSmoke {
    static int count;
    static void check(boolean pass) { if(!pass) throw new AssertionError("check "+count); count++; }
    static void error(String code,Runnable work) { try { work.run(); throw new AssertionError("expected "+code); } catch(ApiService.ApiException e) { check(code.equals(e.code)); } }
    public static void main(String[] args) {
        DemoAdapters d=new DemoAdapters(); ApiService a=new ApiService(d,d);
        a.createStudent("S1","Alex"); a.createStudent("S2","Sam"); a.createCourse("C1","Software",1);
        check(a.getStudent("S1").name().equals("Alex")); check(a.listCourses().size()==1);
        error("DUPLICATE",()->a.createStudent("S1","Alex")); error("DUPLICATE",()->a.createCourse("C1","Software",1));
        error("INVALID_INPUT",()->a.createCourse("C2","Software",0)); error("INVALID_INPUT",()->a.createStudent("bad id","Alex"));
        error("NOT_FOUND",()->a.getStudent("S3")); error("NOT_FOUND",()->a.register("S1","C2"));
        var r=a.register("S1","C1"); check(r.status().equals("QUEUED")); check(a.getRegistration(r.requestId()).status().equals("QUEUED")); d.processNext();
        check(a.getRegistration(r.requestId()).status().equals("ENROLLED")); check(a.getCourse("C1").enrolled()==1);
        var duplicate=a.register("S1","C1"); d.processNext(); check(a.getRegistration(duplicate.requestId()).message().contains("already"));
        var full=a.register("S2","C1"); d.processNext(); check(a.getRegistration(full.requestId()).status().equals("REJECTED")); check(a.getCourse("C1").enrolled()==1);
        var failed=new ApiService(d,cmd->{throw new IllegalStateException();}); error("UNAVAILABLE",()->failed.register("S1","C1"));
        System.out.println("PASS: "+count+" core checks");
    }
}
