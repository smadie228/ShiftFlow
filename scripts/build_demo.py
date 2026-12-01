#!/usr/bin/env python3
"""Build a standalone demonstration APK. Never installs the application."""
from pathlib import Path
import argparse, os, shutil, subprocess
ROOT=Path(__file__).resolve().parents[1]
def choose(path,name):
    p=Path(path)/name
    for x in [p,p.with_suffix('.exe'),p.with_suffix('.bat')]:
        if x.is_file():return str(x)
    raise SystemExit('Missing build tool: '+name)
def run(*cmd):
    subprocess.run([str(x) for x in cmd],check=True,cwd=ROOT)
def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--sdk',default=os.getenv('ANDROID_SDK_ROOT') or os.getenv('ANDROID_HOME'))
    parser.add_argument('--java-home',default=os.getenv('JAVA_HOME'))
    parser.add_argument('--build-tools')
    parser.add_argument('--android-jar')
    args=parser.parse_args()
    if not args.java_home:raise SystemExit('Set JAVA_HOME to JDK 17.')
    jdk=Path(args.java_home)/'bin';sdk=Path(args.sdk) if args.sdk else None
    bt=Path(args.build_tools) if args.build_tools else (sdk/'build-tools'/'33.0.2' if sdk else None)
    jar=Path(args.android_jar) if args.android_jar else (sdk/'platforms'/'android-33'/'android.jar' if sdk else None)
    if not bt or not jar or not jar.is_file():raise SystemExit('Install Android SDK platform 33 and build-tools 33.0.2.')
    native=ROOT/'native';out=ROOT/'build';out.mkdir(exist_ok=True)
    for name in ['classes','dex','tests']:
        p=out/name
        if p.exists():shutil.rmtree(p)
        p.mkdir()
    os.environ['JAVA_HOME']=args.java_home
    os.environ['PATH']=str(jdk)+os.pathsep+os.environ.get('PATH','')
    src=sorted((native/'src').rglob('*.java'))
    run(choose(jdk,'javac'),'-encoding','UTF-8','--release','8','-classpath',jar,'-d',out/'classes',*src)
    tests=sorted((ROOT/'tests/java').glob('*Test.java'))
    classpath=os.pathsep.join(map(str,[out/'classes',jar]))
    run(choose(jdk,'javac'),'-encoding','UTF-8','--release','8','-classpath',classpath,'-d',out/'tests',*tests)
    for test in tests:run(choose(jdk,'java'),'-cp',os.pathsep.join(map(str,[out/'classes',out/'tests',jar])),'local.shiftflow.demo.'+test.stem)
    run(choose(jdk,'jar'),'cf',out/'classes.jar','-C',out/'classes','.')
    run(choose(bt,'d8'),'--min-api','26','--lib',jar,'--output',out/'dex',out/'classes.jar')
    run(choose(bt,'aapt'),'package','-f','-M',native/'AndroidManifest.xml','-S',native/'res','-A',native/'assets','-I',jar,'-F',out/'unsigned.apk')
    subprocess.run([choose(bt,'aapt'),'add',str(out/'unsigned.apk'),'classes.dex'],cwd=out/'dex',check=True)
    run(choose(bt,'zipalign'),'-f','-p','4',out/'unsigned.apk',out/'aligned.apk')
    key=out/'demo-signing.jks'
    if not key.exists():
        run(choose(jdk,'keytool'),'-genkeypair','-keystore',key,'-storetype','JKS','-alias','shiftflow-demo','-storepass','android','-keypass','android','-dname','CN=ShiftFlow Demo','-keyalg','RSA','-keysize','2048','-validity','10000','-noprompt')
    apk=out/'ShiftFlow-v9.3-demo.apk'
    run(choose(bt,'apksigner'),'sign','--ks',key,'--ks-key-alias','shiftflow-demo','--ks-pass','pass:android','--key-pass','pass:android','--out',apk,out/'aligned.apk')
    run(choose(bt,'apksigner'),'verify','--verbose',apk)
    print('BUILD PASS:',apk)
if __name__=='__main__':main()
