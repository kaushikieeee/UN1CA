#!/system/bin/sh
# Start the embedded S23 Ultra Tweaks runtime with stable choices enabled by default.
V=/data/adb/s23tweaks
D=/system/etc/s23-ultra-tweaks
mkdir -p "$V"
if [ ! -s "$V/choices" ]; then
  sim=$(getprop gsm.sim.operator.numeric | cut -d, -f1)
  csc=$(getprop ro.csc.sales_code)
  carrier=callrec
  case "$sim" in 404*|405*) [ "$csc" = INS ] || carrier=india ;; esac
  printf '%s\n' "airdrop wifi7 battery features $carrier hotspot6g display logvideo vulkan colortone camextras tenbit cam24fps weather dual5g" > "$V/choices"
fi
[ -f "$V/autostart" ] || touch "$V/autostart"
exec /system/bin/sh "$D/service.sh"
