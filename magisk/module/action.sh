#!/system/bin/sh
MODDIR=${0%/*}
cd "$MODDIR" || exit 1
printf 'HyperCar Display Fix 2.0.0-beta6\n'
if [ -e disable ] || [ -e remove ] || [ -e stop ]; then echo 'Disabled'; fi
printf 'Guard PID: '; pidof hc-display-fix || echo 'not running'
printf 'Shizuku PID: '; pidof shizuku_server || echo 'not running'
[ ! -f events.log ] || tail -n 16 events.log
exit 0