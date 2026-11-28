#!/usr/bin/env python3
"""安徽工程大学 宿舍电费查询（命令行版）

用法:
    python 查电费.py 34 "女05#楼" 324
    python 查电费.py 65 "梦溪7-1栋" 101
不带参数时查默认房间。
"""
import json
import re
import sys
import urllib.parse
import urllib.request

URL = "http://tysf.ahpu.edu.cn:8063/web/Common/Tsm.html"
HEADERS = {
    "Content-Type": "application/x-www-form-urlencoded; charset=UTF-8",
    "Accept": "application/json, text/javascript, */*; q=0.01",
    "X-Requested-With": "XMLHttpRequest",
    "Origin": "http://tysf.ahpu.edu.cn:8063",
    "Referer": "http://tysf.ahpu.edu.cn:8063/web/common/checkEle.html",
    "User-Agent": ("Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 "
                   "(KHTML, like Gecko) Chrome/134.0.6998.39 Mobile Safari/537.36"),
}


def query(building_id: str, building: str, room: str, timeout: int = 15) -> dict:
    payload = {
        "query_elec_roominfo": {
            "aid": "0030000000002501",
            "account": "52885",
            "room": {"roomid": room, "room": room},
            "floor": {"floorid": "", "floor": ""},
            "area": {"area": "安徽工程大学", "areaname": "安徽工程大学"},
            "building": {"buildingid": building_id, "building": building},
        }
    }
    body = urllib.parse.urlencode({
        "jsondata": json.dumps(payload, ensure_ascii=False),
        "funname": "synjones.onecard.query.elec.roominfo",
        "json": "true",
    }).encode()

    req = urllib.request.Request(URL, data=body, method="POST", headers=HEADERS)
    with urllib.request.urlopen(req, timeout=timeout) as resp:
        return json.loads(resp.read().decode("utf-8"))


def balance_of(info: dict) -> float | None:
    msg = info.get("errmsg", "")
    for pattern in (r"剩余电量(\d+\.\d+)", r"(\d+\.\d+)度"):
        m = re.search(pattern, msg)
        if m:
            return float(m.group(1))
    return None


def main() -> int:
    args = sys.argv[1:]
    building_id, building, room = ("34", "女05#楼", "324")
    if len(args) >= 3:
        building_id, building, room = args[0], args[1], args[2]

    info = query(building_id, building, room)["query_elec_roominfo"]
    if info.get("retcode") != "0":
        print(f"[失败] retcode={info.get('retcode')} {info.get('errmsg')}")
        return 1

    bal = balance_of(info)
    print(f"{building} {room} 房  剩余 {bal if bal is not None else '?'} 元")
    print(f"原始返回: {info.get('errmsg')}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
