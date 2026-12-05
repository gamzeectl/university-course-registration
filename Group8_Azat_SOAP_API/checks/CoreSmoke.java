import com.group8.registration.soap.*;
public class CoreSmoke {
    static int count;
    static void check(boolean pass) { if(!pass) throw new AssertionError("check "+count); count++; }
    static void error(String code,Runnable work) { try { work.run(); throw new AssertionError("expected "+code); } catch(ApiService.ApiException e) { check(code.equals(e.code)); } }
    public static void main(String[] args) {
        DemoAdapters d=new DemoAdapters(); ApiService a=new ApiService(d,d);
        a.createStudent("1","Alex","student@example.edu"); a.createStudent("2","Sam","student@example.edu"); a.createCourse("101","Software",1);
        check(a.getStudent("1").name().equals("Alex")); check(a.listCourses().size()==1);
        error("DUPLICATE",()->a.createStudent("1","Alex","student@example.edu")); error("DUPLICATE",()->a.createCourse("101","Software",1));
        error("INVALID_INPUT",()->a.createCourse("102","Software",0)); error("INVALID_INPUT",()->a.createStudent("bad id","Alex","student@example.edu"));
        error("NOT_FOUND",()->a.getStudent("3")); error("NOT_FOUND",()->a.register("1","102"));
        var r=a.register("1","101"); check(r.status().equals("QUEUED")); check(a.getRegistration(r.requestId()).status().equals("QUEUED")); d.processNext();
        check(a.getRegistration(r.requestId()).status().equals("ENROLLED")); check(a.getCourse("101").enrolled()==1);
        var duplicate=a.register("1","101"); d.processNext(); check(a.getRegistration(duplicate.requestId()).message().contains("already"));
        var full=a.register("2","101"); d.processNext(); check(a.getRegistration(full.requestId()).status().equals("REJECTED")); check(a.getCourse("101").enrolled()==1);
        var failed=new ApiService(d,cmd->{throw new IllegalStateException();}); error("UNAVAILABLE",()->failed.register("1","101"));
        check(a.listStudents().size()==2); check(a.getStudent("1").email().equals("student@example.edu"));
        check(a.listStudentRegistrations("1").size()==1); check(a.listRegistrationRequests().size()==3);
        var drop=a.drop("1","101"); d.processNext(); check(a.getRegistration(drop.requestId()).status().equals("DROPPED")); check(a.getCourse("101").enrolled()==0); check(a.listStudentRegistrations("1").isEmpty());
        var repeat=a.drop("1","101"); d.processNext(); check(a.getRegistration(repeat.requestId()).status().equals("REJECTED"));
        error("INVALID_INPUT",()->a.createStudent("4","Bad","bad"));
        System.out.println("PASS: "+count+" core checks");
    }
}
