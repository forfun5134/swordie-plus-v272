#!/usr/bin/env python3
"""Print the brace balance of a Kotlin source with strings and comments stripped.

dev/verify-compile.sh counts `{` and `}` with tr to catch a truncated file cheaply. A regex literal or a comment can
hold a brace, so a file whose raw counts differ gets a second, exact look from this script before it is called
truncated.

Usage: dev/brace-balance.py FILE   (prints "OPEN CLOSE", both integers)
"""
import re
import sys

src = open(sys.argv[1], encoding="utf-8").read()
src = re.sub(r'"""[\s\S]*?"""', '""', src)          # raw strings
src = re.sub(r'/\*[\s\S]*?\*/', '', src)            # block comments
src = re.sub(r'//[^\n]*', '', src)                  # line comments
src = re.sub(r'"([^"\\\n]|\\.)*"', '""', src)       # string literals
print(src.count('{'), src.count('}'))
