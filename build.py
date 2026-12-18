"""Local build only. No game process, downloads or writes to launcher directories."""
import os,subprocess,zipfile,json,tempfile,shutil
from pathlib import Path
os.chdir(Path(__file__).resolve().parent)
mc=Path(os.environ.get('APPDATA',Path.home()/'.local/share'))/'.minecraft'
jdk_setting=os.environ.get('LAB_JDK') or os.environ.get('JAVA_HOME')
if jdk_setting is None and os.name=='nt':
    jdk_setting=Path(os.environ['LOCALAPPDATA'])/'Packages/Microsoft.4297127D64EC6_8wekyb3d8bbwe/LocalCache/Local/runtime/java-runtime-epsilon/windows-x64/java-runtime-epsilon'
if jdk_setting is None:
    raise ValueError('Set LAB_JDK to a JDK 25 installation')
java=Path(jdk_setting)/'bin'/('java.exe' if os.name=='nt' else 'java')
out=Path('build')
out.mkdir(exist_ok=True)
libs=mc/'libraries'
version=os.environ.get('LAB_MC_VERSION','26.3')
man=mc/'versions'/version/(version+'.json')
if os.environ.get('LAB_DEPENDENCY_CACHE'):
    base=Path(os.environ['LAB_DEPENDENCY_CACHE']).resolve()
    man=base/'version.json'
    game=base/'client.jar'
    carpet=base/'carpet.jar'
    libs=base/'META-INF/libraries'
    loader=base/'fabric-loader-0.20.1.jar'
    mixin=base/'sponge-mixin-0.17.5+mixin.0.8.7.jar'
else:
    loader=libs/'net/fabricmc/fabric-loader/0.20.1/fabric-loader-0.20.1.jar'
    mixin=next(libs.rglob('sponge-mixin-0.17.5+mixin.0.8.7.jar'))
    if version=='26.3':
        game=mc/'versions/26.3/26.3.jar'
        carpet=mc/'mods/fabric-carpet-26.3+v260915.jar'
    else:
        base=Path(os.environ['LAB_VERSION_DEPS']).resolve()
        game=base/'client.jar'
        carpet=base/'carpet.jar'
        libs=base/'META-INF/libraries'
assert json.loads(man.read_bytes())['id']==version
paths=[game,carpet,loader,mixin]
for lib in json.loads(man.read_bytes())['libraries']:
    if 'artifact' in lib['downloads']:
        f=libs/lib['downloads']['artifact']['path']
        if f.exists() and f.name.startswith(('guava-','gson-','brigadier-','datafixerupper-','authlib-','slf4j-api-','fastutil-','jspecify-','joml-','netty-buffer-','netty-common-')):paths.append(f)
with tempfile.TemporaryDirectory(dir=out) as tmp:
    root=Path(tmp)
    extra=root/'extra.jar'
    with zipfile.ZipFile(loader) as jar:extra.write_bytes(jar.read('META-INF/jars/mixinextras-fabric-0.5.5.jar'))
    paths.append(extra)
    for f in paths:assert f.is_file(),f
    classes=root/'main'
    cp=os.pathsep.join(map(str,paths))
    variants={'26.3':'v263','26.4':'v264'}
    sources=[source for directory in ('main','test',variants[version]) for source in (Path('src')/directory/'java').rglob('*.java')]
    junit=Path(os.environ.get("LAB_JUNIT_LIB","../../lab/gradle/gradle-8.14.3/lib")).resolve()
    testlibs=[junit/"junit-4.13.2.jar",junit/"hamcrest-core-1.3.jar"]
    if all(t.is_file() for t in testlibs):
        cp+=os.pathsep+os.pathsep.join(map(str,testlibs))
        sources+=list(Path("src/junit/java").rglob("*.java"))
    elif os.environ.get("LAB_REQUIRE_JUNIT"):
        raise FileNotFoundError("Set LAB_JUNIT_LIB to a directory with JUnit 4.13.2 and Hamcrest Core 1.3")
    else:
        print("JUnit unavailable. Running standalone checks only.")
    args=['-proc:none','-encoding','UTF-8','-cp',cp,'-d',str(classes),'--sources',*map(str,sources)]
    subprocess.run([java,'-XX:ActiveProcessorCount=2','-Xmx384m','Compile.java',*args],check=True)
    gson=next(p for p in paths if p.name.startswith('gson-'))
    subprocess.run([java,'-XX:ActiveProcessorCount=2','-Xmx96m','-ea','-cp',os.pathsep.join(map(str,[classes,gson,next(p for p in paths if p.name.startswith("brigadier-"))])),'lab.bots.Checks'],check=True)
    if all(t.is_file() for t in testlibs):
        subprocess.run([java,'-XX:ActiveProcessorCount=2','-Xmx128m','-ea','-cp',os.pathsep.join(map(str,[classes,gson,next(p for p in paths if p.name.startswith("brigadier-")),
            next(p for p in paths if p.name.startswith("authlib-")),*testlibs])),'org.junit.runner.JUnitCore','lab.bots.IntegrationChecks'],check=True)
    artifact=out/('carpet-essentials-0.1.0'+('' if version=='26.3' else '+mc'+version)+'.jar')
    with zipfile.ZipFile(root/'pack.jar','w',zipfile.ZIP_DEFLATED) as jar:
        for folder in [classes,Path('src/main/resources')]:
            for f in folder.rglob('*'):
                if not f.is_file() or f.name.split('$')[0].removesuffix('.class').endswith('Checks'):
                    continue
                if f.name=='fabric.mod.json' and version!='26.3':
                    metadata=json.loads(f.read_bytes())
                    with zipfile.ZipFile(carpet) as dep:
                        carpet_version=json.loads(dep.read('fabric.mod.json'))['version']
                    metadata['depends'].update(minecraft=version,carpet=carpet_version)
                    jar.writestr('fabric.mod.json',json.dumps(metadata,indent=2))
                else:
                    jar.write(f,f.relative_to(folder))
        jar.write('LICENSE')
    with zipfile.ZipFile(root/'pack.jar') as jar:
        assert jar.testzip() is None
        meta=json.loads(jar.read('fabric.mod.json'))
        mix=json.loads(jar.read(meta['mixins'][0]))
        names=meta['entrypoints']['main']+[mix['package']+'.'+n for n in mix['mixins']]
        for name in names:
            data=jar.read(name.replace('.','/')+'.class')
            assert data[:4].hex()=='cafebabe' and int.from_bytes(data[6:8],'big')==69
        assert not any('Checks' in n for n in jar.namelist())
    shutil.copyfile(root/'pack.jar',artifact)
    print(artifact)

