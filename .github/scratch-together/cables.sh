set +e; H=$PWD/../.github/scratch-together; T=src/main/java/com/captaincody/easyenergyexpanded; M=$PWD/run/mods
[ $1 = mekanism ] && { (cd ../mek && ./gradlew jar -x test > /tmp/m.log 2>&1; tail -4 /tmp/m.log); mkdir -p $M; cp $(ls ../mek/build/libs/*.jar | grep -vE 'sources|javadoc|api|dditions|enerators|ools' | head -1) $M/; }
bash $H/mods.sh $1 $M; for m in pipez enderio; do bash $H/mods.sh $m /tmp/cmp > /dev/null; done
for j in /tmp/cmp/*.jar; do unzip -qo $j "META-INF/jarjar/*.jar" -d /tmp/nest; done
cp /tmp/jars/easytools*.jar /tmp/jars/easystorage*.jar $M/; cp $H/*.java $T/test/
sed -i 's/^        TESTS.register(modBus);/        CableTests.add(TESTS);\n        TrioTests.add(TESTS);\n        TESTS.register(modBus);/' $T/test/EnergyGameTests.java
grep -q "Logger LOG" $T/EasyEnergyExpanded.java || sed -i 's/^    public static final String MODID.*/&\n    public static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("EEE");/' $T/EasyEnergyExpanded.java
sed -i "0,/^dependencies {/s//dependencies {\n    compileOnly fileTree('\/tmp\/cmp')\n    compileOnly fileTree('\/tmp\/nest')\n    compileOnly fileTree(dir: '\/tmp\/jars', excludes: ['easyenergy*'])/" build.gradle
echo "=== mods"; ls $M; timeout 1500 ./gradlew runGameTestServer > smoke.log 2>&1
grep -h "CABLES" smoke.log | sed 's/.*CABLES/CABLES/' | sort -u
grep -nE "error:|symbol|location|tests passed|LogTestReporter|failed|Missing|requires|FATAL|IllegalState|Caused by" smoke.log | grep -v "shearable\|loot_table not" | cut -c1-330 | head -70; tail -6 smoke.log | cut -c1-200
grep -qE "All [0-9]+ required tests passed" smoke.log
