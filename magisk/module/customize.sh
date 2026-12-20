[ "$API" -eq 37 ] && [ "$(getprop ro.build.fingerprint)" = "google/cheetah/cheetah:17/CP3A.261005.002.A1/16269273:user/release-keys" ] || abort 'Requires tested Pixel 7 Pro Android 17 firmware'
set_perm_recursive "$MODPATH" 0 0 0755 0644
set_perm "$MODPATH/guard.jar" 0 0 0400
for s in "$MODPATH"/*.sh; do set_perm "$s" 0 0 0700; done
ui_print 'HyperCar Display Fix: v2 requires the matching Vector system module.'