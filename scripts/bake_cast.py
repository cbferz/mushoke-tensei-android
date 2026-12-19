"""Regenerate the two character resources from CC0 hm08 and CC BY 4.0 Fox.
Run blender -b --factory-startup --disable-autoexec -P scripts/bake_cast.py -- base.obj Fox.glb
"""
import bpy,sys,struct,math
from pathlib import Path
import numpy as np
base,fox=map(Path,sys.argv[-2:])
dst=Path('app/src/main/assets/characters')
bpy.ops.wm.read_factory_settings(use_empty=True)
vertices=[];faces=[];body=False
for line in base.read_text().splitlines():
    if line.startswith("v "):vertices.append(tuple(map(float,line.split()[1:])))
    if line.startswith("g "):body=line.strip()=="g body"
    if body and line.startswith('f '):
        f=[int(k.split('/')[0])-1 for k in line.split()[1:]]
        if all(vertices[i][1]>5.775 for i in f):faces.append(f)
ids=sorted(set(i for f in faces for i in f))
idx={v:k for k,v in enumerate(ids)}
mesh=bpy.data.meshes.new("head")
mesh.from_pydata([vertices[i] for i in ids],[],[[idx[i] for i in f] for f in faces])
mesh.update();obj=bpy.data.objects.new('sculpt',mesh)
bpy.context.scene.collection.objects.link(obj)
mod=obj.modifiers.new("mobile","DECIMATE")
mod.use_collapse_triangulate=True
with (dst/'faces.bin').open('wb') as out:
    for ratio in (.29,.079):
        mod.ratio=ratio
        deps=bpy.context.evaluated_depsgraph_get();bpy.context.view_layer.update()
        o=obj.evaluated_get(deps);m=o.to_mesh();m.calc_loop_triangles()
        print('head',len(m.vertices),len(m.loop_triangles))
        out.write(struct.pack('<ii',len(m.vertices),len(m.loop_triangles)*3))
        for v in m.vertices:
            out.write(struct.pack('<6f',*v.co,*v.normal))
        for tri in m.loop_triangles:out.write(struct.pack('<3H',*tri.vertices))
        o.to_mesh_clear()
bpy.ops.import_scene.gltf(filepath=str(fox.resolve()))
arm=bpy.data.objects['root'];obj=bpy.data.objects['fox']
for tr in arm.animation_data.nla_tracks:tr.mute=True
pixels=np.array(bpy.data.images['Image_0'].pixels[:],dtype=float).reshape((1024,1024,4))
m=obj.data
ind=np.array([l.vertex_index for l in m.loops],dtype=int)
uv=np.array([l.uv[:] for l in m.uv_layers[0].data]).reshape((-1,3,2)).mean(1)
colors=pixels[(uv[:,1]*1024).astype(int)%1024,(uv[:,0]*1024).astype(int)%1024,:3]
colors=np.round(255*np.clip(colors,0,1)**(1/2.2)).astype('u1')
print("fox",len(m.vertices),len(ind),len(np.unique(colors,axis=0)))
with (dst/'wild.bin').open('wb') as out:
    out.write(struct.pack('<ii',len(m.vertices),len(ind)))
    out.write(ind.astype('<u2').tobytes());out.write(colors.tobytes())
    for name,n in [('Survey',42),('Walk',18),('Run',24)]:
        arm.animation_data.action=a=bpy.data.actions[name+'_root']
        out.write(struct.pack('<if',n,a.frame_range[1]/24))
        for j in range(n):
            t=j*a.frame_range[1]/n
            bpy.context.scene.frame_set(int(t),subframe=t%1)
            deps=bpy.context.evaluated_depsgraph_get();o=obj.evaluated_get(deps);m=o.to_mesh()
            xyz=np.array([(o.matrix_world@v.co)[:] for v in m.vertices])[:,[0,2,1]]*[1,1,-1]*.0118
            if j==0:print(name,xyz.min(0).round(2),xyz.max(0).round(2))
            out.write(np.round(xyz*12000).astype('<i2').tobytes())
            o.to_mesh_clear()
