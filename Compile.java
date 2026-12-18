import javax.tools.*;
import java.util.*;
import java.util.zip.*;
import java.net.URI;
import java.io.*;

// Read the local classpath with ZipFile. The sandbox disallows the real-path
// lookup performed by the default ZipFS provider when closing archives.
class Compile {
    static final class Entry extends SimpleJavaFileObject {
        final ZipFile zip;
        final ZipEntry entry;
        Entry(ZipFile zip, ZipEntry entry) {
            super(URI.create("mem:///"+entry.getName()),Kind.CLASS);
            this.zip=zip; this.entry=entry;
        }
        public InputStream openInputStream() throws IOException { return zip.getInputStream(entry); }
        String binary() { return entry.getName().replace('/','.').replaceFirst("[.]class$",""); }
    }
    static final class Manager extends ForwardingJavaFileManager<StandardJavaFileManager> {
        final Map<String,List<Entry>> packages=new HashMap<>();
        final List<ZipFile> archives=new ArrayList<>();
        Manager(StandardJavaFileManager fm) { super(fm); }
        void add(String file) throws IOException {
            ZipFile zip=new ZipFile(file);
            archives.add(zip);
            zip.stream().filter(e->e.getName().endsWith(".class") && !e.getName().startsWith("META-INF/")).forEach(e->{
                String n=e.getName();
                if(n.contains("/")) packages.computeIfAbsent(n.substring(0,n.lastIndexOf('/')).replace('/','.'), k->new ArrayList<>()).add(new Entry(zip,e));
            });
        }
        public String inferBinaryName(Location l,JavaFileObject f) {
            return f instanceof Entry e ? e.binary() : super.inferBinaryName(l,f);
        }
        public Iterable<JavaFileObject> list(Location l,String pkg,Set<JavaFileObject.Kind> kinds,boolean recurse) throws IOException {
            var base=super.list(l,pkg,kinds,recurse);
            if(l!=StandardLocation.CLASS_PATH || !kinds.contains(JavaFileObject.Kind.CLASS)) return base;
            List<JavaFileObject> result=new ArrayList<>();
            base.forEach(result::add);
            result.addAll(packages.getOrDefault(pkg,List.of()));
            return result;
        }
        public void close() throws IOException {
            for(var zip:archives) zip.close();
            super.close();
        }
    }
    public static void main(String[] args) throws Exception {
        var compiler=ToolProvider.getSystemJavaCompiler();
        var fm=compiler.getStandardFileManager(null,null,null);
        var all=Arrays.asList(args);
        int start=all.indexOf("--sources");
        int cp=all.indexOf("-cp")+1;
        try(var manager=new Manager(fm)) {
            var dirs=new ArrayList<String>();
            for(String f:args[cp].split(File.pathSeparator)) {
                if(f.endsWith(".jar")) manager.add(f);
                else dirs.add(f);
            }
            args[cp]=String.join(File.pathSeparator,dirs);
            var sources=fm.getJavaFileObjectsFromStrings(all.subList(start+1,all.size()));
            if(!compiler.getTask(null,manager,null,all.subList(0,start),null,sources).call())
                throw new IOException("Compilation failed");
        }
    }
}
