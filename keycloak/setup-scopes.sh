#!/usr/bin/env bash
# Creates the application scopes and offers them to the BFF client. Safe to run again.
set -euo pipefail

kcadm=/opt/keycloak/bin/kcadm.sh
realm=leairning

"$kcadm" config credentials --server http://keycloak:8080 --realm master \
    --user "$KEYCLOAK_ADMIN" --password "$KEYCLOAK_ADMIN_PASSWORD"

# Prints the id of the row whose second column equals $1, reading "id,name" CSV.
id_of() {
    local id name
    while IFS=, read -r id name; do
        if [ "$name" = "$1" ]; then echo "$id"; fi
    done
}

client=$("$kcadm" get clients -r "$realm" -q clientId=leairning-bff --fields id,clientId --format csv --noquotes | id_of leairning-bff)

for scope in notebooks:read notebooks:write sources:write chat studio learning; do
    id=$("$kcadm" get client-scopes -r "$realm" --fields id,name --format csv --noquotes | id_of "$scope")
    if [ -z "$id" ]; then
        id=$("$kcadm" create client-scopes -r "$realm" -s "name=$scope" -s protocol=openid-connect \
            -s 'attributes."include.in.token.scope"=true' -i)
    fi
    "$kcadm" update "clients/$client/optional-client-scopes/$id" -r "$realm"
done

echo "Scopes ready."
