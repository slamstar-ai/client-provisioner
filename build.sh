#!/bin/bash
# Builds client-provisioner.war. Needs a JDK 17+ and the Jakarta Servlet API jar (JBoss ships it).
set -e
JBOSS=${JBOSS:-/opt/eap8/jboss-eap-8.1}
API=$(find "$JBOSS/modules" -name 'jakarta.servlet-api*.jar' | head -1)
[ -z "$API" ] && { echo "servlet api jar not found - set JBOSS"; exit 1; }
rm -rf build && mkdir -p build/classes
javac -encoding UTF-8 -d build/classes -cp "$API" src/com/lux/provisioner/*.java
mkdir -p build/war/WEB-INF/classes
cp -r web/* build/war/
find build/war -type f \
  \( -name '*.bak*' -o -name '*.before-*' \) \
  -delete
cp -r build/classes/* build/war/WEB-INF/classes/
cp resources/defaults.properties build/war/WEB-INF/classes/
(cd build/war && jar cf ../client-provisioner.war .)
echo "Built build/client-provisioner.war"
echo "Deploy: cp build/client-provisioner.war $JBOSS/standalone/deployments/ && touch $JBOSS/standalone/deployments/client-provisioner.war.dodeploy"
