#!/bin/bash
set -e
mkdir -p lib
M=https://repo1.maven.org/maven2
for p in net/sf/ucanaccess/ucanaccess/5.0.1/ucanaccess-5.0.1.jar \
         com/healthmarketscience/jackcess/jackcess/3.0.1/jackcess-3.0.1.jar \
         org/hsqldb/hsqldb/2.5.0/hsqldb-2.5.0.jar \
         org/apache/commons/commons-lang3/3.8.1/commons-lang3-3.8.1.jar \
         commons-logging/commons-logging/1.2/commons-logging-1.2.jar
do
  f=lib/$(basename $p)
  [ -f "$f" ] || curl -fL -o "$f" "$M/$p"
done
javac PM2App.java
DISPLAY=${DISPLAY:-:1} java -cp ".:lib/*" PM2App
