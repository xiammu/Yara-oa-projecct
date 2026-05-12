<template>
  <view class="container">
    <view class="title">嫣然·智慧工地</view>
    <view class="sub">微信小程序端骨架</view>
    <button type="primary" @click="goMockProject">查看示例项目</button>
  </view>
</template>

<script setup>
const goMockProject = () => {
  uni.showToast({
    title: '这里后续接入项目列表接口',
    icon: 'none'
  });
};
</script>

<style scoped>
.container {
  padding: 40rpx;
}
.title {
  font-size: 40rpx;
  font-weight: bold;
  margin-bottom: 20rpx;
}
.sub {
  font-size: 26rpx;
  color: #666;
  margin-bottom: 40rpx;
}
</style>

