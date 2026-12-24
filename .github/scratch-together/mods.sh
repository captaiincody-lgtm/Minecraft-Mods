# mods.sh <set> <folder>: downloads the cable mods of a set
S=$1; mkdir -p $2; cd $2; D=https://cdn.modrinth.com/data; w() { [ "$S" = all ] || [ "$S" = $1 ]; }
proj() { u=$(curl -sG -H "User-Agent: mod-compat-check" https://api.modrinth.com/v2/project/$1/version --data-urlencode 'loaders=["neoforge"]' --data-urlencode 'game_versions=["26.1.2","26.1"]' | jq -r '.[0].files[0].url'); curl -sfLO "$u" || echo "NO $1"; }
w pipez && curl -sfLO $D/iRmWy6ga/versions/1hVEeHBs/pipez-neoforge-1.2.31%2B26.1.2.jar
w enderio && curl -sfLO $D/49ZofO4f/versions/PobkdAts/enderio-9.0.8-alpha.jar
w moderndynamics && curl -sfLO $D/fMpvLrnF/versions/2Hfb8P7A/Modern-Dynamics-26.1.2.1.jar
w energizedpower && curl -sfLO $D/6pku8gW1/versions/UVvEGGdh/energizedpower-3.0.13%2B26.1.x-neoforge.jar
w powah && { curl -sfLO $D/KZO4S4DO/versions/bymXTkIP/Powah-7.0.4-alpha.jar; proj guideme; proj cloth-config; }
ls; true
