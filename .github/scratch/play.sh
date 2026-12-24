set +e
mkdir -p run/config shots; echo eula=true > run/eula.txt
printf 'online-mode=false\nlevel-type=minecraft\\:flat\ngamemode=survival\nspawn-protection=0\ngenerate-structures=false\nview-distance=4\nspawn-monsters=false\ndifficulty=peaceful\npause-when-empty-seconds=0\n' > run/server.properties
printf 'onboardAccessibility:false\nskipMultiplayerWarning:true\njoinedFirstServer:true\ntutorialStep:none\npauseOnLostFocus:false\nnarrator:0\nguiScale:3\nmaxFps:30\nrenderDistance:3\nsoundCategory_master:0.0\n' > run/options.txt
echo 'showLoadWarnings = false' > run/config/neoforge-client.toml
./gradlew runServer > server.log 2>&1 &
for i in $(seq 120); do grep -q 'Done (' server.log && break; sleep 2; done
Xvfb :9 -screen 0 1280x720x24 +extension GLX & export DISPLAY=:9 LIBGL_ALWAYS_SOFTWARE=1
sleep 2; openbox & sleep 1; ./gradlew runClient > client.log 2>&1 &
for i in $(seq 50); do grep -q 'joined the game' server.log && break; sleep 2; done
w() { for k in $(seq 250); do grep -q "SELFTEST PAGE $1\$" client.log && break; sleep 0.2; done; }
xdotool mousemove 60 650; for n in 0 1 2 3 4 5 6 7 8; do w $n; sleep 0.7; import -window root shots/p$n.png; done
touch run/stopme;  for k in $(seq 40); do grep -q 'ThreadedAnvilChunkStorage: All\|All dimensions are saved' server.log && break; sleep 1; done; sleep 4; rm run/stopme
timeout 100 ./gradlew runServer > server2.log 2>&1
ls -laR run/world/data | grep -A3 -i stores | head -30; find run/world -path "*stores*" -name "*.dat" -size +50k -exec ls -la {} +; echo ==== SELFTEST; grep -h 'SELFTEST\|be read right now\|Could not save' server2.log | cut -c1-300; grep -h SELFTEST server.log client.log | cut -c1-260
echo ==== ERR; grep -hiE "ERROR|Exception|Missing texture|Unable to" client.log server.log | grep -vi narrator | cut -c1-300 | head -40; tail -5 client.log | cut -c1-300
for f in shots/p*.png; do convert $f -quality 82 ${f%.png}.jpg; echo "IMG $(basename $f .png) $(base64 -w0 ${f%.png}.jpg)"; done
exit 0
