import bpy, math, sys, json, os
from mathutils import Vector
from bpy_extras.object_utils import world_to_camera_view
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out', '')
def reset(w=1080,h=1080,samples=96):
    bpy.ops.wm.read_factory_settings(use_empty=True)
    s=bpy.context.scene; s.render.engine='CYCLES'; s.cycles.samples=samples
    s.cycles.use_denoising=True
    s.cycles.max_bounces=8
    s.render.resolution_x=w; s.render.resolution_y=h; s.render.film_transparent=True
    s.render.image_settings.file_format='PNG'; s.render.image_settings.color_mode='RGBA'
    s.view_settings.view_transform='AgX'
    try: s.view_settings.look='AgX - Medium High Contrast'
    except Exception as e: print(e)
    s.view_settings.exposure=0.12
    w=bpy.data.worlds.new('w'); s.world=w; w.use_nodes=True
    bg=w.node_tree.nodes.get('Background') or w.node_tree.nodes.new('ShaderNodeBackground')
    bg.inputs[0].default_value=(0.93,0.95,1,1); bg.inputs[1].default_value=0.42
    return s
def mat(name,col,rough=.5,metal=0,bump=None,emit=0,trans=0,noise=None):
    m=bpy.data.materials.new(name); m.use_nodes=True; nt=m.node_tree; b=nt.nodes['Principled BSDF']
    b.inputs['Base Color'].default_value=(*col,1); b.inputs['Roughness'].default_value=rough; b.inputs['Metallic'].default_value=metal
    if trans: b.inputs['Transmission Weight'].default_value=trans
    if emit: b.inputs['Emission Color'].default_value=(*col,1); b.inputs['Emission Strength'].default_value=emit
    if noise:
        n=nt.nodes.new('ShaderNodeTexNoise'); n.inputs['Scale'].default_value=noise[0]; n.inputs['Detail'].default_value=8; n.inputs['Distortion'].default_value=1.5
        r=nt.nodes.new('ShaderNodeValToRGB'); r.color_ramp.elements[0].position=.42; r.color_ramp.elements[1].position=.58
        r.color_ramp.elements[0].color=(*noise[1],1); r.color_ramp.elements[1].color=(*col,1)
        t=nt.nodes.new('ShaderNodeTexCoord'); nt.links.new(t.outputs['Object'],n.inputs['Vector'])
        nt.links.new(n.outputs[0],r.inputs[0]); nt.links.new(r.outputs[0],b.inputs['Base Color'])
    if bump:
        n=nt.nodes.new('ShaderNodeTexNoise'); n.inputs['Scale'].default_value=bump[0]
        bp=nt.nodes.new('ShaderNodeBump'); bp.inputs['Strength'].default_value=bump[1]
        nt.links.new(n.outputs[0],bp.inputs['Height']); nt.links.new(bp.outputs[0],b.inputs['Normal'])
    return m
def fin(o,m,bevel=0,smooth=False):
    o.data.materials.append(m)
    if bevel:
        b=o.modifiers.new('b','BEVEL'); b.width=bevel; b.segments=3; b.limit_method='ANGLE'
    if smooth:
        for p in o.data.polygons: p.use_smooth=True
    return o
def box(c,d,m,bevel=.05,rot=(0,0,0)):
    bpy.ops.mesh.primitive_cube_add(size=1,location=c,rotation=rot); o=bpy.context.object; o.scale=d
    bpy.ops.object.transform_apply(location=False,rotation=False,scale=True); return fin(o,m,bevel)
def cyl(c,r,h,m,bevel=.05,v=96,r2=None):
    bpy.ops.mesh.primitive_cone_add(vertices=v,radius1=r,radius2=r if r2 is None else r2,depth=h,location=c)
    o=bpy.context.object; fin(o,m,bevel)
    for p in o.data.polygons: p.use_smooth=len(p.vertices)==4
    return o
def ring(c,r,t,m,h=.02):
    bpy.ops.mesh.primitive_torus_add(location=c,major_radius=r,minor_radius=t,major_segments=160,minor_segments=6); o=bpy.context.object; o.scale.z=h/t; return fin(o,m,0,True)
def sphere(c,r,m,scale=(1,1,1)):
    bpy.ops.mesh.primitive_uv_sphere_add(segments=48,ring_count=24,radius=r,location=c); o=bpy.context.object; o.scale=scale; return fin(o,m,0,True)
def mesh(name,v,f,m,bevel=0):
    me=bpy.data.meshes.new(name); me.from_pydata(v,[],f); me.update(); o=bpy.data.objects.new(name,me); bpy.context.collection.objects.link(o); return fin(o,m,bevel)
def light(loc,target,energy,size,col=(1,1,1)):
    l=bpy.data.lights.new('l','AREA'); l.energy=energy; l.size=size; l.color=col
    o=bpy.data.objects.new('l',l); o.location=loc; o.rotation_euler=(Vector(target)-Vector(loc)).to_track_quat('-Z','Y').to_euler(); bpy.context.collection.objects.link(o)
def camera(loc,target,lens=50,shift=(0,0)):
    c=bpy.data.cameras.new('c'); c.lens=lens; o=bpy.data.objects.new('c',c); o.location=loc
    o.rotation_euler=(Vector(target)-Vector(loc)).to_track_quat('-Z','Y').to_euler(); bpy.context.collection.objects.link(o); bpy.context.scene.camera=o; c.clip_end=2000; c.shift_x,c.shift_y=shift; return o
def render(n): bpy.context.scene.render.filepath=OUT+n; bpy.ops.render.render(write_still=True)
def project(cam,pts,lift=.0):
    """[x,y,visible] in 0..1, origin top left."""
    s=bpy.context.scene; dg=bpy.context.evaluated_depsgraph_get(); r=[]
    for p in pts:
        p=Vector(p); q=world_to_camera_view(s,cam,p); d=p-cam.location; L=d.length
        hit=s.ray_cast(dg,cam.location,d.normalized(),distance=L-.25)[0]
        r.append([round(q.x,4),round(1-q.y,4),0 if hit else 1])
    return r
