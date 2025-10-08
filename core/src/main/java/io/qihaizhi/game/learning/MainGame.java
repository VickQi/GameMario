package io.qihaizhi.game.learning;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

/**
 * 主游戏类，继承自ApplicationAdapter
 * 实现所有平台共享的游戏逻辑
 */
public class MainGame extends ApplicationAdapter {
    // 世界尺寸常量
    private static final float WORLD_WIDTH = 4000;
    private static final float VIEW_HEIGHT = 480;
    private static final float VIEW_WIDTH = 800;
    
    // 渲染器
    private SpriteBatch batch;
    
    // 相机和视口
    private OrthographicCamera camera;
    private Viewport viewport;
    
    // 背景纹理
    private Texture background;
    
    // 地面纹理
    private Texture ground;

    // 玩家奔跑动画帧数组
    private TextureRegion[] runFrames;
    
    // 玩家静止状态纹理
    private Texture playerIdle;

    // 玩家奔跑状态纹理
    private Texture playerRun;

    // 奔跑动画对象
    private Animation<TextureRegion> runAnimation;

    // 静止状态帧
    private TextureRegion idleFrame;

    // 玩家位置坐标
    private float playerX;
    private float playerY;
    
    // 玩家水平移动速度（像素/秒）
    private float playerSpeed = 200;

    // 垂直速度和重力相关参数
    private float yVelocity = 0;
    private float gravity = 800f;
    private float jumpStrength = 400;

    // 地面高度
    private float groundHeight = 64;
    
    // 动画帧数常量
    private final int FRAMES_COUNT = 4;

    //--------------游戏状态-------------------
    // 玩家是否在地面上
    private boolean onGround = true;
    
    // 玩家是否在移动
    private boolean moving = false;
    
    // 玩家角色是否朝向右方
    private boolean facingRight = true;

    //--------------计时相关变量-------------------
    // 游戏开始时间（用于动画播放）
    private float startTime;
    
    // 背景滚动偏移量
    private float bgScroll;

    /**
     * 初始化游戏资源
     * 在应用启动时调用一次
     */
    @Override
    public void create() {
        // 初始化相机
        camera = new OrthographicCamera();
        camera.position.set(VIEW_WIDTH/2f, VIEW_HEIGHT/2f,0);
        
        // 初始化视口
        viewport = new FitViewport(VIEW_WIDTH, VIEW_HEIGHT, camera);

        camera.update();
        
        // 初始化渲染器
        batch = new SpriteBatch();
        
        // 加载背景图
        background = new Texture("background.png");
        
        // 加载地面图
        ground = new Texture("ground.png");
        
        // 加载玩家纹理
        playerIdle = new Texture("sprites/player.png");
        playerRun = new Texture("sprites/player_run.png");
        
        // 创建奔跑动画帧
        TextureRegion[][] temp = TextureRegion.split(
            playerRun, 
            playerRun.getWidth() / FRAMES_COUNT, 
            playerRun.getHeight()
        );
        
        runFrames = new TextureRegion[FRAMES_COUNT];
        for (int i = 0; i < FRAMES_COUNT; i++) {
            runFrames[i] = temp[0][i];
        }
        
        // 确保每一帧都没有被反转过
        for (TextureRegion tr : runFrames) {
            tr.flip(false, false);
        }
        
        // 创建奔跑动画，每帧持续0.1秒，循环播放
        runAnimation = new Animation<>(0.1f, runFrames);
        runAnimation.setPlayMode(Animation.PlayMode.LOOP);
        
        // 初始化静止帧
        idleFrame = new TextureRegion(playerIdle);

        // 设置玩家初始位置
        playerX = WORLD_WIDTH / 2f - 32;
        playerY = groundHeight;

        // 初始化计时器
        startTime = 0f;
        bgScroll = 0;
    }

    /**
     * 调整窗口大小时调用
     * @param width 新的宽度
     * @param height 新的高度
     */
    @Override
    public void resize(int width, int height) {
        // 更新视口
        viewport.update(width, height);
    }

    /**
     * 渲染游戏画面
     * 每帧调用一次
     */
    @Override
    public void render() {
        // 获取帧间隔时间
        float delta = Gdx.graphics.getDeltaTime();
        
        // 处理用户输入
        handleInput(delta);
        
        // 应用物理效果
        applyPhysics(delta);
        
        // 更新计时器
        startTime += delta;

        // 更新背景滚动
        bgScroll += delta * 50;
        if (bgScroll > background.getWidth()) {
            bgScroll = 0;
        }
        
        // 更新相机位置以跟随玩家
        updateCamera();

        // 清屏
        Gdx.gl.glClearColor(0, 0, 0, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        // 设置批处理的投影矩阵
        batch.setProjectionMatrix(camera.combined);
        
        // 开始绘制
        batch.begin();

        // 绘制背景（实现循环滚动效果）
        for(int i=0; i<WORLD_WIDTH; i+=background.getWidth()){
            batch.draw(background, i, 0);
        }
        // 绘制地面（平铺整个世界宽度）
        for (int i = 0; i < WORLD_WIDTH; i += ground.getWidth()) {
            batch.draw(ground, i, 0);
        }

        // 根据玩家状态选择当前帧
        TextureRegion playerFrame;
        if (!onGround) {
            // 在空中时显示静止帧
            playerFrame = idleFrame;
        } else if (moving) {
            // 移动时播放奔跑动画
            playerFrame = runAnimation.getKeyFrame(startTime, true);
        } else {
            // 静止时显示静止帧
            playerFrame = idleFrame;
        }

        // 根据玩家朝向翻转纹理
        if (!facingRight && !playerFrame.isFlipX()) {
            playerFrame.flip(true, false);
        }
        if (facingRight && playerFrame.isFlipX()) {
            playerFrame.flip(true, false);
        }
        
        // 绘制玩家
        batch.draw(playerFrame, playerX, playerY);

        // 结束绘制
        batch.end();
    }

    /**
     * 处理用户输入
     * @param delta 帧时间间隔
     */
    private void handleInput(float delta) {
        // 重置移动状态
        moving = false;
        
        // 左右移动处理
        if (Gdx.input.isKeyPressed(Input.Keys.LEFT)) {
            playerX -= playerSpeed * delta;
            moving = true;
            facingRight = false;
        } else if (Gdx.input.isKeyPressed(Input.Keys.RIGHT)) {
            playerX += playerSpeed * delta;
            moving = true;
            facingRight = true;
        }

        // 跳跃处理（仅在地面上时可跳跃）
        if (Gdx.input.isKeyPressed(Input.Keys.UP) && onGround) {
            yVelocity = jumpStrength;
            onGround = false;
        }

        // 边界检测
        if (playerX < 0) {
            playerX = 0;
        }
        if (playerX > WORLD_WIDTH - playerIdle.getWidth()) {
            playerX = WORLD_WIDTH - playerIdle.getWidth();
        }
    }

    /**
     * 应用物理效果（重力、跳跃等）
     * @param delta 帧时间间隔
     */
    private void applyPhysics(float delta) {
        // 只有在空中时才应用重力
        if (!onGround) {
            // 应用重力
            yVelocity -= gravity * delta;
            
            // 更新垂直位置
            playerY += yVelocity * delta;

            // 着地检测
            if (playerY <= groundHeight) {
                playerY = groundHeight;
                yVelocity = 0;
                onGround = true;
            }
        }
    }

    /**
     * 更新相机位置，使其跟随玩家角色
     * 相机始终尝试将玩家保持在屏幕中心，但不会超出世界边界
     */
    private void updateCamera() {
        // 将相机位置设置为玩家位置加上偏移量，使玩家位于屏幕中心
        camera.position.x = playerX + 32;
        
        // 计算屏幕宽度的一半
        float halfWidth = viewport.getScreenWidth() / 2f;
        
        // 限制相机在世界左边界内
        if(camera.position.x < halfWidth){
            camera.position.x = halfWidth;
        }
        
        // 限制相机在世界右边界内
        if(camera.position.x > WORLD_WIDTH - halfWidth){
            camera.position.x = WORLD_WIDTH - halfWidth;
        }
        
        // 更新相机矩阵
        camera.update();
    }

    /**
     * 释放游戏资源
     * 在应用关闭时调用
     */
    @Override
    public void dispose() {
        batch.dispose();
        background.dispose();
        ground.dispose();
        playerIdle.dispose();
        playerRun.dispose();
    }
}