"""Пересборка classes3.dex из java/. Нужны JDK, android.jar (API 28+) и d8 или dx.
Запуск: python build_java.py путь/к/android.jar"""
import pathlib,shutil,subprocess,sys,tempfile
jar=sys.argv[1]
src=[str(p) for p in pathlib.Path('java').rglob('*.java')]
with tempfile.TemporaryDirectory() as t:
 out=pathlib.Path(t,'classes');out.mkdir()
 subprocess.run(['javac','-encoding','UTF-8','-source','8','-target','8','-bootclasspath',jar,'-d',str(out),*src],check=True)
 d8=shutil.which('d8')
 if d8:
  subprocess.run([d8,'--min-api','26','--lib',jar,'--output',t,*map(str,out.rglob('*.class'))],check=True)
  shutil.copy(pathlib.Path(t,'classes.dex'),'classes3.dex')
 else:
  subprocess.run([shutil.which('dx') or 'dalvik-exchange','--dex','--min-sdk-version=26','--output=classes3.dex',str(out)],check=True)
print('classes3.dex готов')
