"""Construit assets/districts.geojson depuis une réponse Overpass (relations admin_level=10, `out geom`).

Usage : python3 build_districts.py reponse.json districts.geojson
"""

import json
import math
import sys

METERS_PER_DEGREE = 111_320
TOLERANCE_METERS = 2.0


def distance_to_segment(point, start, end):
    scale = math.cos(math.radians(point[1]))
    px, py = (point[0] - start[0]) * scale, point[1] - start[1]
    dx, dy = (end[0] - start[0]) * scale, end[1] - start[1]
    length = dx * dx + dy * dy
    ratio = max(0, min(1, (px * dx + py * dy) / length)) if length else 0
    return math.hypot(px - ratio * dx, py - ratio * dy) * METERS_PER_DEGREE


def simplify(points):
    if len(points) < 3:
        return points
    distances = [distance_to_segment(p, points[0], points[-1]) for p in points[1:-1]]
    farthest = max(range(len(distances)), key=distances.__getitem__)
    if distances[farthest] <= TOLERANCE_METERS:
        return [points[0], points[-1]]
    middle = farthest + 1
    return simplify(points[: middle + 1])[:-1] + simplify(points[middle:])


def join_ways(ways, name):
    rings = []
    while ways:
        ring = ways.pop(0)
        while ring[0] != ring[-1]:
            index = next((i for i, way in enumerate(ways) if ring[-1] in (way[0], way[-1])), None)
            if index is None:
                raise ValueError(f"Contour ouvert : {name}")
            way = ways.pop(index)
            ring = ring + (way if way[0] == ring[-1] else way[::-1])[1:]
        rings.append(ring)
    return rings


def to_feature(relation):
    name = relation["tags"]["name"]
    # Chaque tronçon est simplifié seul : deux quartiers voisins gardent ainsi la même frontière.
    ways = [
        simplify([(p["lon"], p["lat"]) for p in member["geometry"]])
        for member in relation["members"]
        if member["type"] == "way" and member["role"] == "outer"
    ]
    center = next(m for m in relation["members"] if m["type"] == "node")
    return {
        "type": "Feature",
        "properties": {"id": str(relation["id"]), "name": name, "label": [center["lon"], center["lat"]]},
        "geometry": {"type": "MultiPolygon", "coordinates": [[ring] for ring in join_ways(ways, name)]},
    }


def main():
    source, target = sys.argv[1:]
    with open(source, encoding="utf-8") as file:
        response = json.load(file)
    collection = {
        "type": "FeatureCollection",
        "source": "OpenStreetMap, ODbL, relations boundary=administrative admin_level=10",
        "osm_date": response["osm3s"]["timestamp_osm_base"],
        "features": [to_feature(relation) for relation in response["elements"]],
    }
    with open(target, "w", encoding="utf-8") as file:
        json.dump(collection, file, ensure_ascii=False, separators=(",", ":"))
        file.write("\n")


if __name__ == "__main__":
    main()
