# GODEZ build configuration.
#
# Godot does not allow disable_3d in editor builds. Keep the editor build
# compatible with upstream defaults, and pass disable_3d=yes explicitly when
# building GODEZ 2D export templates.
#
# Example:
#   scons platform=linuxbsd target=template_debug disable_3d=yes

disable_3d = False
disable_physics_3d = False
disable_navigation_3d = False
