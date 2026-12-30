#!/bin/sh
# Genera el par de claves RSA para firmar (Productos) y validar (ambos) los JWT.
# Idempotente: si ya existen, no las regenera.
set -eu

PRIVADA="${DESTINO_PRIVADA:-/claves/privada}"
PUBLICA="${DESTINO_PUBLICA:-/claves/publica}"
mkdir -p "$PRIVADA" "$PUBLICA"

if [ -s "$PRIVADA/privada.pem" ] && [ -s "$PUBLICA/publica.pem" ]; then
  echo "Claves JWT ya existentes: no se regeneran."
  exit 0
fi

openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out "$PRIVADA/privada.pem"
openssl rsa -pubout -in "$PRIVADA/privada.pem" -out "$PUBLICA/publica.pem"
# Los servicios corren como usuario no root; cada volumen solo se monta donde hace falta.
chmod 644 "$PRIVADA/privada.pem" "$PUBLICA/publica.pem"
echo "Claves JWT generadas."
