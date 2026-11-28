#!/system/bin/sh

TAG="RezossAirdropFlags"
GMS_DIR="/data/data/com.google.android.gms"
DB="$GMS_DIR/databases/phenotype.db"
SNAP="$GMS_DIR/files/phenotype/shared/com.google.android.gms.nearby.pb"
SQ="/vendor/bin/sqlite3"
PB="/vendor/bin/pbflag"
TMP="/data/local/tmp/rezoss_airdrop_gms"
FLAGS="45704091 45723015 sharing_package_whitelist_check_bypass"

[ -x "$SQ" ] && [ -x "$PB" ] || { log -t "$TAG" "sqlite3 or pbflag missing"; exit 0; }
[ -f "$DB" ] || { log -t "$TAG" "phenotype.db not found (locked or GMS not initialized)"; exit 0; }

rm -rf "$TMP"
mkdir -p "$TMP" || exit 0

cp "$DB" "$TMP/p.db" || { rm -rf "$TMP"; exit 0; }
[ -f "$DB-wal" ] && cp "$DB-wal" "$TMP/p.db-wal"

PKG_ID=$("$SQ" "$TMP/p.db" "SELECT config_package_id FROM config_packages WHERE name='com.google.android.gms.nearby';" 2>/dev/null)
if [ -z "$PKG_ID" ]; then
    log -t "$TAG" "com.google.android.gms.nearby not in phenotype.db yet"
    rm -rf "$TMP"
    exit 0
fi

IN_LIST=""
SQL="PRAGMA integrity_check;"
for f in $FLAGS; do
    IN_LIST="${IN_LIST:+$IN_LIST, }'$f'"
    SQL="$SQL INSERT OR IGNORE INTO flag_overrides (config_package_id, account_id, name, value, type, source) VALUES ($PKG_ID, 0, '$f', 1, 2, 0);"
done
SQL="$SQL INSERT OR IGNORE INTO experiment_states_to_overrides (experiment_state_id, override_id) SELECT s.experiment_state_id, o.override_id FROM experiment_states s, flag_overrides o WHERE s.config_package_id=$PKG_ID AND o.config_package_id=$PKG_ID AND o.name IN ($IN_LIST); PRAGMA wal_checkpoint(TRUNCATE);"

OK=$("$SQ" "$TMP/p.db" "$SQL" 2>/dev/null | head -1)
if [ "$OK" != "ok" ]; then
    log -t "$TAG" "phenotype.db integrity check failed ($OK)"
    rm -rf "$TMP"
    exit 0
fi

am force-stop com.google.android.gms >/dev/null 2>&1
cat "$TMP/p.db" > "$DB" && rm -f "$DB-wal" "$DB-shm"

if [ -f "$SNAP" ]; then
    cp "$SNAP" "$TMP/s.pb"
    PB_OK=1
    for f in $FLAGS; do
        if "$PB" "$TMP/s.pb" "$TMP/s.next" "$f" 1 >/dev/null 2>&1; then
            mv "$TMP/s.next" "$TMP/s.pb"
        else
            case "$f" in
                *[!0-9]*)
                    if ! grep -Fq "$f" "$TMP/s.pb"; then
                        NL=${#f}; EL=$((NL + 4))
                        if [ "$NL" -lt 128 ] && [ "$EL" -lt 128 ]; then
                            printf "\\$(printf '%03o' 42)\\$(printf '%03o' $EL)\\$(printf '%03o' 10)\\$(printf '%03o' $NL)%s\\030\\001" "$f" >> "$TMP/s.pb"
                        else
                            PB_OK=0; break
                        fi
                    fi ;;
                *) PB_OK=0; break ;;
            esac
        fi
    done
    [ "$PB_OK" = 1 ] && cat "$TMP/s.pb" > "$SNAP"
fi

rm -rf "$TMP"
log -t "$TAG" "applied AirDrop Nearby phenotype flags"
