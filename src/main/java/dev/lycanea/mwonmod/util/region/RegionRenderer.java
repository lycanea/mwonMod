package dev.lycanea.mwonmod.util.region;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import dev.lycanea.mwonmod.Config;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelTerrainRenderContext;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.List;
import java.util.Optional;

public class RegionRenderer {
    private static RegionRenderer instance;
    private static final RenderPipeline FILLED_THROUGH_WALLS = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
            .withLocation(Identifier.parse("mwonmod:pipeline/debug_filled_box_through_walls"))
            .withDepthStencilState(Optional.empty())
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .build()
    );
    private static final RenderPipeline LINES_THROUGH_WALLS = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.LINES_SNIPPET)
            .withLocation(Identifier.parse("mwonmod:pipeline/debug_filled_box_through_walls"))
            .withDepthStencilState(Optional.empty())
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .build()
    );
    private RegionRenderState regionState;

    private static final Vector4f COLOR_MODULATOR = new Vector4f(1f, 1f, 1f, 1f);
    private static final Vector3f MODEL_OFFSET = new Vector3f();
    private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
    private static final StagedVertexBuffer STAGED_BUFFER = new StagedVertexBuffer(() -> "Waypoints Buffer", RenderType.SMALL_BUFFER_SIZE);
    private StagedVertexBuffer.Draw draw;


    public static RegionRenderer getInstance() {
        return instance;
    }

    public void init() {
        instance = this;
        LevelExtractionEvents.END_EXTRACTION.register(this::extractWaypoint);
        LevelRenderEvents.BEFORE_RENDER_PASS.register(this::prepare);
        LevelRenderEvents.END_MAIN.register(_ -> STAGED_BUFFER.endFrame());
    }

    private void extractWaypoint(LevelExtractionContext context) {
        // Access data from the world or anything here in the extraction phase.
        // You can only access the (immutable and thread safe) render state in the drawing phase.
        if (!Config.HANDLER.instance().debugMode) {
            this.regionState = null;
            return;
        }
        Region currentRegion = RegionLoader.getCurrentRegion();
        if (currentRegion != null) {
            Vec3i min = currentRegion.min.offset(RegionLoader.plot_origin.x-5245744,0,RegionLoader.plot_origin.y-5243392);
            Vec3i max = currentRegion.max.offset(RegionLoader.plot_origin.x-5245744,0,RegionLoader.plot_origin.y-5243392);
            this.regionState = new RegionRenderState(min.getX(), min.getY(), min.getZ(), max.getX()+1, max.getY()+1, max.getZ()+1, 0f, 1f, 0f, 1f);
        }
    }

    private void prepare(LevelTerrainRenderContext context) {
        RenderPipeline linesRenderPipeline = RegionRenderer.LINES_THROUGH_WALLS;
        RenderPipeline filledRenderPipeline = RegionRenderer.FILLED_THROUGH_WALLS;
        VertexFormat formatBinding = linesRenderPipeline.getVertexFormatBinding(0);

        assert formatBinding != null;

        PrimitiveTopology primitive = linesRenderPipeline.getPrimitiveTopology();
        StagedVertexBuffer.Draw draw = STAGED_BUFFER.appendDraw(formatBinding, primitive, primitive == PrimitiveTopology.QUADS ? RenderSystem.getProjectionType().vertexSorting() : null);

        this.renderWaypoint(context, draw);

        STAGED_BUFFER.upload();

        this.draw = draw;
    }

    private void renderWaypoint(LevelTerrainRenderContext context, StagedVertexBuffer.Draw draw) {
        Matrix4f matrix = new Matrix4f();
        Vec3 camera = context.levelState().cameraRenderState.pos;

        matrix.translate((float) -(camera.x-5245744), (float) -camera.y, (float) -(camera.z-5243392));

        final VertexConsumer builder = STAGED_BUFFER.getVertexBuilder(draw);

        if (this.regionState != null) {
//            this.renderFilledBox(matrix, builder, this.regionState.x1(), this.regionState.y1(), this.regionState.z1(), this.regionState.x2(), this.regionState.y2(), this.regionState.z2(), this.regionState.r(), this.regionState.g(), this.regionState.b(), this.regionState.a());
            this.renderOutlineBox(matrix, builder, this.regionState.x1(), this.regionState.y1(), this.regionState.z1(), this.regionState.x2(), this.regionState.y2(), this.regionState.z2(), this.regionState.r(), this.regionState.g(), this.regionState.b(), this.regionState.a());
//            builder.addVertex(matrix,0F,0F,0F).setColor(1,1,1,1).setNormal(new PoseStack.Pose(), 0F,0F,0F).setLineWidth(2F);
//            builder.addVertex(matrix,5F,5F,5F).setColor(1,1,1,1).setNormal(new PoseStack.Pose(), 0F,0F,0F).setLineWidth(2F);
        }
    }

    private void renderFilledBox(Matrix4fc positionMatrix, VertexConsumer buffer, float minX, float minY, float minZ, float maxX, float maxY, float maxZ, float red, float green, float blue, float alpha) {
        // Front Face
        buffer.addVertex(positionMatrix, minX, minY, maxZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, maxX, minY, maxZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, maxX, maxY, maxZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, minX, maxY, maxZ).setColor(red, green, blue, alpha);

        // Back face
        buffer.addVertex(positionMatrix, maxX, minY, minZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, minX, minY, minZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, minX, maxY, minZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, maxX, maxY, minZ).setColor(red, green, blue, alpha);

        // Left face
        buffer.addVertex(positionMatrix, minX, minY, minZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, minX, minY, maxZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, minX, maxY, maxZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, minX, maxY, minZ).setColor(red, green, blue, alpha);

        // Right face
        buffer.addVertex(positionMatrix, maxX, minY, maxZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, maxX, minY, minZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, maxX, maxY, minZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, maxX, maxY, maxZ).setColor(red, green, blue, alpha);

        // Top face
        buffer.addVertex(positionMatrix, minX, maxY, maxZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, maxX, maxY, maxZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, maxX, maxY, minZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, minX, maxY, minZ).setColor(red, green, blue, alpha);

        // Bottom face
        buffer.addVertex(positionMatrix, minX, minY, minZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, maxX, minY, minZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, maxX, minY, maxZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, minX, minY, maxZ).setColor(red, green, blue, alpha);
    }

    private void drawLine(Matrix4fc positionMatrix, VertexConsumer buffer, Vector3f start, Vector3f end, float red, float green, float blue, float alpha, float width) {
        buffer.addVertex(positionMatrix, start.x, start.y, start.z).setColor(red, green, blue, alpha).setNormal(end.x - start.x,end.y - start.y,end.z - start.z).setLineWidth(width);
        buffer.addVertex(positionMatrix, end.x, end.y, end.z).setColor(red, green, blue, alpha).setNormal(end.x - start.x,end.y - start.y,end.z - start.z).setLineWidth(width);
    }

    private void renderOutlineBox(Matrix4fc positionMatrix, VertexConsumer buffer, float minX, float minY, float minZ, float maxX, float maxY, float maxZ, float red, float green, float blue, float alpha) {
        List<Vector3f> posZFace = List.of(
                new Vector3f(minX,minY,maxZ),
                new Vector3f(maxX,minY,maxZ),
                new Vector3f(maxX,maxY,maxZ),
                new Vector3f(minX,maxY,maxZ)
        );
        List<Vector3f> negZFace = List.of(
                new Vector3f(minX,minY,minZ),
                new Vector3f(maxX,minY,minZ),
                new Vector3f(maxX,maxY,minZ),
                new Vector3f(minX,maxY,minZ)
        );

        for (int i = 0, faceSize = posZFace.size(); i < faceSize; i++) {
            Vector3f currentVertex = posZFace.get(i);
            Vector3f nextVertex = posZFace.get((i+1) % (faceSize));

            drawLine(positionMatrix, buffer, currentVertex, nextVertex, red, green, blue, alpha, 5);
        }

        for (int i = 0, faceSize = negZFace.size(); i < faceSize; i++) {
            Vector3f currentVertex = negZFace.get(i);
            Vector3f nextVertex = negZFace.get((i+1) % (faceSize));

            drawLine(positionMatrix, buffer, currentVertex, nextVertex, red, green, blue, alpha, 5);
        }

        drawLine(positionMatrix, buffer, new Vector3f(minX,maxY,minZ), new Vector3f(minX,maxY,maxZ), red, green, blue, alpha, 5);
        drawLine(positionMatrix, buffer, new Vector3f(maxX,maxY,minZ), new Vector3f(maxX,maxY,maxZ), red, green, blue, alpha, 5);
        drawLine(positionMatrix, buffer, new Vector3f(minX,minY,minZ), new Vector3f(minX,minY,maxZ), red, green, blue, alpha, 5);
        drawLine(positionMatrix, buffer, new Vector3f(maxX,minY,minZ), new Vector3f(maxX,minY,maxZ), red, green, blue, alpha, 5);
    }

    public void draw(RenderPass renderPass) {
        if (this.draw == null) {
            return;
        }

        StagedVertexBuffer.ExecuteInfo info = STAGED_BUFFER.getExecuteInfo(this.draw);

        if (info == null) {
            return;
        }

        GpuBufferSlice dynamicTransforms = RenderSystem.getDynamicUniforms()
                .writeTransform(RenderSystem.getModelViewMatrixCopy(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);

        renderPass.pushDebugGroup(() -> "Fabric Docs Example Pipeline Rendering");
        renderPass.setPipeline(RenderSystem.getCompiledPipeline(LINES_THROUGH_WALLS));

        RenderSystem.bindDefaultUniforms(renderPass);
        renderPass.setUniform("DynamicTransforms", dynamicTransforms);

        // Bind texture if applicable:
        // Sampler0 is used for texture inputs in vertices
        // renderPass.setUniform("Sampler0", draw.textureSetup.texure0(), draw.textureSetup.sampler0());

        renderPass.setVertexBuffer(0, info.vertexBuffer().slice());
        renderPass.setIndexBuffer(info.indexBuffer(), info.indexType());

        // The base vertex is the starting index when we copied the data into the vertex buffer divided by vertex size
        renderPass.drawIndexed(info.indexCount(), 1, info.firstIndex(), info.baseVertex(), 0);
        renderPass.popDebugGroup();
    }

    public static void close() {
        STAGED_BUFFER.close();
    }

    // Render states should be immutable, thread safe, and fast to create.
    private record RegionRenderState(int x1, int y1, int z1, int x2, int y2, int z2, float r, float g, float b, float a) { }
}