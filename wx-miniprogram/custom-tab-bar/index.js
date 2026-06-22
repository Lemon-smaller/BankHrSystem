Component({
  data: {
    selected: 0,
    list: [
      { pagePath: '/pages/index/index', text: '首页', short: '首' },
      { pagePath: '/pages/attendance/attendance', text: '考勤', short: '勤' },
      { pagePath: '/pages/leave/leave', text: '请假', short: '假' },
      { pagePath: '/pages/performance/performance', text: '绩效', short: '绩' },
      { pagePath: '/pages/profile/profile', text: '我的', short: '我' }
    ]
  },
  methods: {
    switchTab(event) {
      const { index, path } = event.currentTarget.dataset
      this.setData({ selected: index })
      wx.switchTab({ url: path })
    }
  }
})
