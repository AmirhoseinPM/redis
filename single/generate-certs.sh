#!/usr/bin/env bash
set -e

mkdir -p certs/ca certs/server certs/client

# 1) Create CA
openssl genrsa -out certs/ca/ca.key 4096
openssl req -x509 -new -nodes -key certs/ca/ca.key -sha256 -days 3650 \
  -subj "/C=US/ST=State/L=City/O=MyOrg/OU=Redis CA/CN=redis-ca" \
  -out certs/ca/ca.crt

# 2) Server key & CSR
openssl genrsa -out certs/server/server.key 4096
openssl req -new -key certs/server/server.key \
  -subj "/C=US/ST=State/L=City/O=MyOrg/OU=Redis Server/CN=redis" \
  -out certs/server/server.csr

# 3) Sign server cert with CA (include SAN for localhost and container name)
cat > certs/server/openssl.cnf <<EOF
[ req ]
distinguished_name = req_distinguished_name
req_extensions = v3_req
[ req_distinguished_name ]
[ v3_req ]
subjectAltName = @alt_names
[ alt_names ]
DNS.1 = localhost
DNS.2 = redis
IP.1 = 127.0.0.1
EOF

openssl x509 -req -in certs/server/server.csr -CA certs/ca/ca.crt -CAkey certs/ca/ca.key \
  -CAcreateserial -out certs/server/server.crt -days 3650 -sha256 -extfile certs/server/openssl.cnf -extensions v3_req

# optional: create client cert (if using mTLS)
openssl genrsa -out certs/client/client.key 4096
openssl req -new -key certs/client/client.key -subj "/CN=spring-client" -out certs/client/client.csr

cat > certs/client/openssl.cnf <<EOF
[ req ]
req_extensions = v3_req
[ v3_req ]
extendedKeyUsage = clientAuth
EOF

openssl x509 -req -in certs/client/client.csr -CA certs/ca/ca.crt -CAkey certs/ca/ca.key \
  -CAcreateserial -out certs/client/client.crt -days 3650 -sha256 -extfile certs/client/openssl.cnf -extensions v3_req

echo "Certificates generated in ./certs"
