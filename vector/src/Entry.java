package cc.evan.hclab;
import android.os.Build;
import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedInterface.ExceptionMode;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
public final class Entry extends XposedModule {
 @Override public void onSystemServerStarting(SystemServerStartingParam param){
  try{
   if(!Gate.supports(Build.VERSION.SDK_INT,Build.FINGERPRINT)||android.os.Process.myUid()!=1000||getApiVersion()!=102)return;
   ClassLoader loader=param.getClassLoader();
   Class<?> display=Class.forName("com.android.server.display.LogicalDisplay",false,loader);
   Class<?> mapper=Class.forName("com.android.server.display.LogicalDisplayMapper",false,loader);
   Method method=mapper.getDeclaredMethod("assignDisplayGroupLocked",display);
   if(method.getReturnType()!=void.class||Modifier.isStatic(method.getModifiers()))return;
   final Gate gate=new Gate(display,mapper);
   hook(method).setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain->gate.around(chain.getThisObject(),chain.getArg(0),chain::proceed));
   log(4,"HCGroupLab","v2.0.0-beta1: scoped receiver grouping registered");
  }catch(ReflectiveOperationException|LinkageError|RuntimeException failure){
   android.util.Log.w("HCGroupLab","Registration skipped: "+failure.getClass().getSimpleName());
  }
 }
}
