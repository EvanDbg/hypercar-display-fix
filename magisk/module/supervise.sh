#!/system/bin/sh
MODDIR=${0%/*}
cd "$MODDIR" || exit 1
umask 077
active() { [ -f module.prop ] && [ ! -e disable ] && [ ! -e remove ] && [ ! -e stop ]; }
while active && [ "$(getprop sys.boot_completed)" != 1 ]; do sleep 5; done
active || exit 0
export CLASSPATH="$MODDIR/guard.jar"
tries=0
while active; do
  start=$(date +%s)
  mv -f runtime.log runtime.prev 2>/dev/null
  /system/bin/app_process -Duser.dir="$MODDIR" /system/bin --nice-name=hc-display-fix Guard </dev/null >runtime.log 2>&1
  rc=$?
  active || exit 0
  [ "$rc" -ne 0 ] || exit 0
  if [ $(($(date +%s)-start)) -ge 300 ]; then tries=0; fi
  tries=$((tries+1))
  printf '%s exit=%s attempt=%s\n' "$(date '+%F %T')" "$rc" "$tries" >> runtime.log
  [ "$tries" -lt 5 ] || exit 1
  sleep $((tries*10))
done
