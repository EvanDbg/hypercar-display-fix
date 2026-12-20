#!/system/bin/sh
MODDIR=${0%/*}
cd "$MODDIR" || exit 1
umask 077
if [ ! -e disable ] && [ ! -e remove ] && [ ! -e stop ]; then
  /system/bin/setsid /data/adb/magisk/busybox flock -n "$MODDIR/supervisor.lock" /system/bin/sh "$MODDIR/supervise.sh" </dev/null >/dev/null 2>&1 &
fi
exit 0
