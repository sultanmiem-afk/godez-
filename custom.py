# GODEZ 2D-only build defaults.
# These SCons options exclude the engine's 3D nodes and 3D-specific systems
# from compiled builds while preserving the 2D engine and editor.
# Override from the SCons command line only when intentionally testing.

disable_3d = True
disable_physics_3d = True
disable_navigation_3d = True
