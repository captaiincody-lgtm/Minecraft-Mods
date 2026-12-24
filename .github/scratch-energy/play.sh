set +e
mkdir -p run/config shots; echo eula=true > run/eula.txt
printf 'online-mode=false\nlevel-type=minecraft\\:flat\ngamemode=creative\nspawn-protection=0\ngenerate-structures=false\nview-distance=10\nspawn-monsters=false\ndifficulty=peaceful\npause-when-empty-seconds=0\n' > run/server.properties
printf 'onboardAccessibility:false\nskipMultiplayerWarning:true\njoinedFirstServer:true\ntutorialStep:none\npauseOnLostFocus:false\nnarrator:0\nguiScale:3\nmaxFps:30\nrenderDistance:10\nsoundCategory_master:0.0\n' > run/options.txt
echo 'showLoadWarnings = false' > run/config/neoforge-client.toml
./gradlew runServer > server.log 2>&1 &
for i in $(seq 120); do grep -q 'Done (' server.log && break; sleep 2; done
Xvfb :9 -screen 0 1280x720x24 +extension GLX & export DISPLAY=:9 LIBGL_ALWAYS_SOFTWARE=1
sleep 2; openbox & sleep 1; ./gradlew runClient > client.log 2>&1 &
for i in $(seq 50); do grep -q 'joined the game' server.log && break; sleep 2; done
w() { for k in $(seq 400); do grep -q "SELFTEST PAGE $1\$" server.log && break; sleep 0.2; done; }
xdotool mousemove 1200 700; for n in $(seq 0 13); do w $n; sleep 0.3; import -window root shots/p$n.png; done
sleep 2; echo ==== SELFTEST; grep -h SELFTEST server.log client.log | cut -c1-200
echo ==== ERR; grep -hiE "ERROR|Exception|Missing texture|Unable to|easyenergyexpanded.*(missing|fail)" client.log server.log | grep -vi narrator | cut -c1-300 | head -40; grep -A25 -m2 "^java\|Crash" client.log | head -60; tail -5 client.log | cut -c1-300
for f in shots/p*.png; do convert $f -quality 85 ${f%.png}.jpg; echo "IMG $(basename $f .png) $(base64 -w0 ${f%.png}.jpg)"; done
exit 0
