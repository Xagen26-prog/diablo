# SVG sprite loading

Ashen Engine vendors NanoSVG (MIT-style permissive license; copyright and notice are
retained in the source headers) to parse and rasterize the original SVG atlas at runtime.

The first integration milestone converts `assets/sprites/forest_atlas.svg` into an
RGBA pixel buffer. This deliberately does not claim GPU texture upload or in-world
sprite rendering; those are the next renderer milestone.

On desktop, CMake copies the assets directory beside the built executable. The
loader also checks the current working directory for the same relative path.
