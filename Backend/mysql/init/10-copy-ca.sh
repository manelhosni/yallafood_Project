#!/bin/sh
set -eu

if [ ! -s /var/lib/mysql/ca.pem ]; then
  echo "MySQL auto-generated CA certificate is missing." >&2
  exit 1
fi

cp /var/lib/mysql/ca.pem /mysql-certs/ca.pem
chmod 0444 /mysql-certs/ca.pem
