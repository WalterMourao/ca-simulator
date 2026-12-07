#!/bin/bash
# Uses standalone Tailwind CLI
if [ ! -f tailwindcss ]; then
  curl -sLO https://github.com/tailwindlabs/tailwindcss/releases/latest/download/tailwindcss-linux-x64
  chmod +x tailwindcss-linux-x64
  mv tailwindcss-linux-x64 tailwindcss
fi
./tailwindcss -i ./src/main/resources/static/css/input.css -o ./src/main/resources/static/css/styles.css
