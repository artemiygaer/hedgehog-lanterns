#!/usr/bin/env python3
"""Рендер находок из Forma в Blender. Запуск через blender --background --python."""

import os
from pathlib import Path
import subprocess
import tempfile

import bpy
from mathutils import Vector


SOURCE = Path(__file__).with_name("finds.forma")
OUTPUT = SOURCE.resolve().parents[2] / "core/design/src/main/res/drawable-nodpi"


def aim(obj, point=(0, 0, 0)):
    obj.rotation_euler = (Vector(point) - obj.location).to_track_quat("-Z", "Y").to_euler()


def light(name, location, energy, size, tint):
    data = bpy.data.lights.new(name, "AREA")
    data.energy = energy
    data.size = size
    data.color = tint
    obj = bpy.data.objects.new(name, data)
    bpy.context.collection.objects.link(obj)
    obj.location = location
    aim(obj)


def render():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    OUTPUT.mkdir(parents=True, exist_ok=True)
    npm = "npx.cmd" if os.name == "nt" else "npx"
    with tempfile.TemporaryDirectory() as work:
        model = Path(work) / "finds.glb"
        subprocess.run(
            [npm, "--yes", "forma-3d@0.4.5", "eval", "--scene", "--out", str(model), str(SOURCE)],
            check=True,
        )
        bpy.ops.import_scene.gltf(filepath=str(model))

    scene = bpy.context.scene
    scene.render.engine = "CYCLES"
    scene.cycles.samples = 24
    scene.cycles.use_denoising = True
    scene.render.resolution_x = 192
    scene.render.resolution_y = 192
    scene.render.resolution_percentage = 100
    scene.render.film_transparent = True
    scene.render.image_settings.color_mode = "RGBA"
    scene.view_settings.view_transform = "AgX"
    scene.world = bpy.data.worlds.new("Forest studio")
    scene.world.use_nodes = True
    scene.world.node_tree.nodes["Background"].inputs["Color"].default_value = (0.25, 0.30, 0.34, 1)
    scene.world.node_tree.nodes["Background"].inputs["Strength"].default_value = 0.37

    light("Warm key", (-3, -4, 5), 560, 4.5, (1.0, 0.88, 0.71))
    light("Soft fill", (2, -4, 0.7), 220, 4.0, (0.72, 0.87, 1.0))
    light("Honey rim", (1, 3, 5), 460, 3.0, (1.0, 0.74, 0.48))
    data = bpy.data.cameras.new("Portrait")
    data.type = "ORTHO"
    data.ortho_scale = 1.34
    camera = bpy.data.objects.new("Portrait", data)
    bpy.context.collection.objects.link(camera)
    scene.camera = camera
    meshes = [mesh for mesh in scene.objects if mesh.type == "MESH"]
    for find in ("apple", "mushroom", "leaf", "firefly"):
        matching = [mesh for mesh in meshes if mesh.name.startswith(find + "_")]
        if not matching:
            raise RuntimeError(f"В сцене нет деталей модели {find}")
        for mesh in meshes:
            mesh.hide_render = mesh not in matching
        camera.location = (1.45, -2.35, 7.4) if find == "leaf" else (2.0, -6.0, 2.4)
        aim(camera)
        scene.render.filepath = str(OUTPUT / f"find_{find}.png")
        bpy.ops.render.render(write_still=True)


if __name__ == "__main__":
    render()
