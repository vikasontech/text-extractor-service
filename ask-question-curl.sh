#!/bin/sh

token=$(curl -s -X POST \
  http://localhost:8180/realms/text-extractor/protocol/openid-connect/token \
  -d grant_type=password -d client_id=text-extractor-api \
  -d username=vikas \
  -d password=vikas | jq -r .access_token)

ENCODED=$(python3 -c 'import urllib.parse,sys; print(urllib.parse.quote_plus(" ".join(sys.argv[1:])))' "$@")
# echo ${token}
# echo 'http://localhost:8080/api/v1/rag?query='$ENCODED'&conversationId=c4ef814d-882c-46a0-815d-b2ff00e39504'

curl -s -X 'GET' \
  'http://localhost:8080/api/v1/rag?query='$ENCODED'&conversationId=c4ef814d-882c-46a0-815d-b2ff00e39504' \
  -H 'accept: */*' \
  -H "authorization: bearer $token" | jq .answer
