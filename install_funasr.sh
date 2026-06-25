#!/bin/bash
apt-get update -qq 2>&1 | tail -1
apt-get install -y -qq python3-pip python3-venv 2>&1 | tail -3
pip3 install funasr modelscope 2>&1 | tail -5
python3 -c "import funasr; print('FunASR version:', funasr.__version__)"
