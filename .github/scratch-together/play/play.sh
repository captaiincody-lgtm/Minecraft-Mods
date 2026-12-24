set +e; H=$PWD/../.github/scratch-together; T=src/main/java/com/captaincody/easyenergyexpanded; M=$PWD/run/mods
bash $H/mods.sh all $M; cp /tmp/jars/easytools*.jar /tmp/jars/easystorage*.jar $M/; mkdir -p $T/selftest; cp $H/play/*.java $T/selftest/
sed -i "s/^            client()/            client()\n            programArguments.addAll '--quickPlayMultiplayer', 'localhost:25565', '--width', '1280', '--height', '720'/; 0,/^dependencies {/s//dependencies {\n    compileOnly fileTree(dir: '\/tmp\/jars', excludes: ['easyenergy*'])/" build.gradle
(sudo rm -f /etc/apt/sources.list.d/*microsoft* /etc/apt/sources.list.d/*google* /etc/apt/sources.list.d/azure*; P="xvfb openbox xdotool imagemagick libgl1-mesa-dri libglx-mesa0 libopenal1 mesa-vulkan-drivers"
 for n in 1 2 3; do sudo timeout 60 apt-get -o Acquire::http::Timeout=10 update > /dev/null 2>&1; sudo timeout 100 apt-get install -y --no-install-recommends $P 2>&1 | tail -1; which xdotool && which import && break; done) > /tmp/apt.log 2>&1 &
./gradlew classes > /tmp/c.log 2>&1 || { grep -A3 "error:" /tmp/c.log; exit 1; }; wait
mkdir -p run/config shots; echo eula=true > run/eula.txt
printf 'online-mode=false\nlevel-type=minecraft\\:flat\ngamemode=creative\nspawn-protection=0\ngenerate-structures=false\nview-distance=8\nspawn-monsters=false\ndifficulty=peaceful\npause-when-empty-seconds=0\n' > run/server.properties
printf 'onboardAccessibility:false\nskipMultiplayerWarning:true\njoinedFirstServer:true\ntutorialStep:none\npauseOnLostFocus:false\nnarrator:0\nguiScale:2\nmaxFps:30\nrenderDistance:8\nsoundCategory_master:0.0\n' > run/options.txt
echo 'showLoadWarnings = false' > run/config/neoforge-client.toml
./gradlew runServer > server.log 2>&1 & for i in $(seq 120); do grep -q 'Done (' server.log && break; sleep 2; done
Xvfb :9 -screen 0 1280x720x24 +extension GLX & export DISPLAY=:9 LIBGL_ALWAYS_SOFTWARE=1
sleep 2; openbox & sleep 1; ./gradlew runClient > client.log 2>&1 & for i in $(seq 90); do grep -q 'joined the game' server.log && break; sleep 2; done
xdotool mousemove 1200 700; for n in $(seq 0 6); do for k in $(seq 300); do grep -q "SELFTEST PAGE $n\$" server.log && break; sleep 0.2; done; sleep 0.4; import -window root shots/p$n.png; done
for k in $(seq 100); do grep -q "SELFTEST SAVED" server.log && break; sleep 0.5; done; sleep 4; touch run/stopme; for k in $(seq 60); do grep -q "All dimensions are saved\|BUILD" server.log && break; sleep 1; done; sleep 5; rm run/stopme; touch run/again
timeout 150 ./gradlew runServer > server2.log 2>&1
echo ==== SELFTEST; grep -h SELFTEST server.log client.log server2.log | sed 's/.*SELFTEST/SELFTEST/' | cut -c1-260
echo ==== ERR; grep -hiE "/ERROR|/FATAL|Exception|Missing texture|Unable to load|Mod loading|crash" client.log server.log server2.log | grep -vi "narrator\|DEBUG" | sed 's/^\[[0-9:]*\] //' | sort | uniq -c | sort -rn | cut -c1-280 | head -50; tail -4 client.log | cut -c1-200
for f in shots/p*.png; do convert $f -quality 82 ${f%.png}.jpg; echo "IMG $(basename $f .png) $(base64 -w0 ${f%.png}.jpg)"; done; exit 0
