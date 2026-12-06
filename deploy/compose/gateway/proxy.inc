proxy_set_header Host $host:$server_port;
proxy_set_header X-Forwarded-Host $host:$server_port;
proxy_set_header X-Forwarded-Proto $scheme;
proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
client_max_body_size 25m;
# The session cookie carries the encrypted tokens and makes the login's
# answer several kilobytes large, more than nginx's default buffer.
proxy_buffer_size 64k;
proxy_buffers 8 64k;
