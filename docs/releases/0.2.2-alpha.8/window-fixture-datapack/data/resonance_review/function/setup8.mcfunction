gamemode creative @s
time set day
weather clear
fill 225 80 185 255 102 221 minecraft:air
fill 228 79 188 258 79 218 minecraft:smooth_stone
fill 239 74 202 241 79 204 minecraft:air
setblock 240 80 200 overload_sim:laser_resonance_chamber[facing=north]
item replace entity @s hotbar.0 with overload_sim:transcendent_crystal 64
item replace entity @s hotbar.1 with minecraft:diamond 64
item replace entity @s hotbar.2 with minecraft:nether_star 64
item replace entity @s hotbar.3 with overload_sim:laser_resonance_port 64
item replace entity @s hotbar.4 with minecraft:water_bucket
item replace entity @s hotbar.5 with minecraft:bucket
tp @s 240.5 80 196.5 0 15.6
