# Animation notes

SXBlox uses an original six-part block rig with shoulder, elbow, hip, and knee pivots. The tracks below are hand-authored procedural poses, not copied Roblox keyframe data.

| Track | Motion profile |
|---|---|
| Idle | Small opposing arm sway and subtle body breathing |
| Walk | Alternating 30-degree arm/leg swing, soft vertical bounce |
| Run | Faster 48-degree swing, stronger bounce, bent elbows and knees |
| Jump | Arms raised, knees tucked, looping airborne height |
| Fall | Arms spread, slight forward body pitch |
| Climb | Alternating arm reach and leg lift |
| Swim | Alternating forward arm sweep and flutter kick |
| Swim idle | Relaxed forward arms and gentle leg motion |
| Sit | Hips flexed forward with knees bent |
| Tool hold | One arm held forward with elbow bent |
| Land | Arms settle and knees compress |

Animation speed is state-dependent. The first prototype switches tracks directly; transition blending and input-driven state selection are planned follow-ups.
