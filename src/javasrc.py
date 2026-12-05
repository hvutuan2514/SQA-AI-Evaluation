"""Lightweight Java source utilities (no full parser needed).

* mask():            blank out comments / string+char literals so regexes can't be fooled
* test_methods():    locate JUnit test methods (@Test or JUnit3 'testXxx') with char + line spans
* remove_methods():  delete named test methods (used to prune non-compiling / failing tests)
* neutralize_methods(): rename + @Ignore methods (used to strip bug-triggering tests from B1)
* public_signatures(): public API listing for the LLM prompt
"""
import re


def mask(src: str) -> str:
    out, i, n = [], 0, len(src)
    while i < n:
        c = src[i]
        two = src[i:i + 2]
        if two == "//":
            j = src.find("\n", i)
            j = n if j < 0 else j
            out.append(" " * (j - i)); i = j
        elif two == "/*":
            j = src.find("*/", i + 2)
            j = n if j < 0 else j + 2
            out.append("".join(ch if ch == "\n" else " " for ch in src[i:j])); i = j
        elif src.startswith('"""', i):                       # text block
            j = src.find('"""', i + 3)
            j = n if j < 0 else j + 3
            out.append("".join(ch if ch == "\n" else " " for ch in src[i:j])); i = j
        elif c in "\"'":
            q, j = c, i + 1
            while j < n and src[j] != q:
                j += 2 if src[j] == "\\" else 1
            j = min(j + 1, n)
            out.append(q + " " * (j - i - 2) + q if j - i >= 2 else q); i = j
        else:
            out.append(c); i += 1
    return "".join(out)


def _match(masked, i, open_c, close_c):
    """index of the bracket matching masked[i] (== open_c); -1 if none."""
    depth = 0
    for j in range(i, len(masked)):
        if masked[j] == open_c:
            depth += 1
        elif masked[j] == close_c:
            depth -= 1
            if depth == 0:
                return j
    return -1


def test_methods(src: str):
    """Return list of dicts: name, start, end (char idx, end exclusive), name_idx, void_idx,
    line_start, line_end (1-based, inclusive)."""
    m = mask(src)
    res = []
    for mt in re.finditer(r"\bvoid\s+(\w+)\s*\(", m):
        name = mt.group(1)
        # segment = text since previous member boundary
        b = max(m.rfind(";", 0, mt.start()), m.rfind("}", 0, mt.start()), m.rfind("{", 0, mt.start()))
        seg_start = b + 1
        header = m[seg_start:mt.start()]
        paren = mt.end() - 1
        pclose = _match(m, paren, "(", ")")
        if pclose < 0:
            continue
        has_test_ann = re.search(r"@Test\b", header) is not None
        no_args = m[paren + 1:pclose].strip() == ""
        if not (has_test_ann or (name.startswith("test") and no_args)):
            continue
        k = pclose + 1
        while k < len(m) and m[k] not in "{;":
            k += 1
        if k >= len(m) or m[k] == ";":
            continue
        bclose = _match(m, k, "{", "}")
        if bclose < 0:
            continue
        end = bclose + 1
        res.append(dict(name=name, start=seg_start, end=end, name_idx=mt.start(1),
                        void_idx=mt.start(), line_start=src.count("\n", 0, seg_start + len(header) - len(header.lstrip())) + 1,
                        line_end=src.count("\n", 0, end) + 1))
    return res


def remove_methods(src: str, names):
    names = set(names)
    spans = [(t["start"], t["end"]) for t in test_methods(src) if t["name"] in names]
    for s, e in sorted(spans, reverse=True):
        src = src[:s] + "\n" + src[e:]
    return src


def remove_methods_by_index(src: str, idxs):
    """remove the i-th test methods (handles overloaded names)."""
    tms = test_methods(src)
    for i in sorted(idxs, reverse=True):
        t = tms[i]
        src = src[:t["start"]] + "\n" + src[t["end"]:]
    return src


def neutralize_methods(src: str, names):
    """Rename to __excluded_<name>; add @Ignore only if the file already uses JUnit 4."""
    use_ignore = re.search(r"\bimport\s+org\.junit\.|@Test\b", mask(src)) is not None
    names, edits, count = set(names), [], 0
    for t in test_methods(src):
        if t["name"] in names:
            edits.append((t["name_idx"], "__excluded_"))
            if use_ignore:
                edits.append((t["void_idx"], "@org.junit.Ignore "))
            count += 1
    for idx, txt in sorted(edits, reverse=True):
        src = src[:idx] + txt + src[idx:]
    return src, count


def count_tests(src: str) -> int:
    return len(test_methods(src))


def public_signatures(src: str):
    m = mask(src)
    sigs = []
    pat = re.compile(r"public\s+(?:(?:static|final|synchronized|abstract)\s+)*[\w<>\[\],.?& ]+?\s+\w+\s*\([^)]*\)(?:\s*throws\s+[\w., ]+)?")
    for mt in pat.finditer(m):
        s = " ".join(src[mt.start():mt.end()].split())
        if not re.match(r"public\s+(class|interface|enum)\b", s):
            sigs.append(s)
    cm = re.search(r"public\s+(?:final\s+|abstract\s+)*class\s+(\w+)", m)
    if cm:
        for mt in re.finditer(r"public\s+%s\s*\([^)]*\)(?:\s*throws\s+[\w., ]+)?" % cm.group(1), m):
            sigs.append(" ".join(src[mt.start():mt.end()].split()))
    return list(dict.fromkeys(sigs))


def package_of(src: str):
    mt = re.search(r"^\s*package\s+([\w.]+)\s*;", mask(src), re.M)
    return mt.group(1) if mt else ""


def public_class_name(src: str):
    mt = re.search(r"\bpublic\s+(?:final\s+|abstract\s+)*class\s+(\w+)", mask(src))
    return mt.group(1) if mt else None
