import {
  AfterViewInit,
  Component,
  ElementRef,
  Input,
  OnChanges,
  OnDestroy,
  ViewChild,
} from '@angular/core';
import * as echarts from 'echarts/core';
import { LineChart } from 'echarts/charts';
import { GridComponent, TooltipComponent } from 'echarts/components';
import { CanvasRenderer } from 'echarts/renderers';

echarts.use([LineChart, GridComponent, TooltipComponent, CanvasRenderer]);

@Component({
  selector: 'app-line-chart',
  standalone: true,
  template: `<div #host class="chart-host"></div>`,
  styles: [
    `
      .chart-host {
        width: 100%;
        height: 220px;
      }
    `,
  ],
})
export class LineChartComponent implements AfterViewInit, OnChanges, OnDestroy {
  @ViewChild('host', { static: true }) host!: ElementRef<HTMLDivElement>;

  @Input({ required: true }) values: number[] = [];
  @Input() labels: string[] = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];
  @Input() color = '#5b8def';
  @Input() areaColor = 'rgba(91, 141, 239, 0.18)';

  private chart?: echarts.ECharts;

  ngAfterViewInit() {
    this.chart = echarts.init(this.host.nativeElement);
    this.render();
    window.addEventListener('resize', this.onResize);
  }

  ngOnChanges() {
    this.render();
  }

  ngOnDestroy() {
    window.removeEventListener('resize', this.onResize);
    this.chart?.dispose();
  }

  private onResize = () => this.chart?.resize();

  private render() {
    if (!this.chart) {
      return;
    }

    this.chart.setOption({
      grid: { left: 28, right: 12, top: 20, bottom: 28 },
      tooltip: { trigger: 'axis' },
      xAxis: {
        type: 'category',
        data: this.labels,
        axisLine: { lineStyle: { color: '#334155' } },
        axisLabel: { color: '#94a3b8' },
      },
      yAxis: {
        type: 'value',
        splitLine: { lineStyle: { color: '#1e293b' } },
        axisLabel: { color: '#94a3b8' },
      },
      series: [
        {
          type: 'line',
          smooth: true,
          data: this.values,
          symbol: 'circle',
          symbolSize: 7,
          lineStyle: { width: 2.5, color: this.color },
          itemStyle: { color: this.color },
          areaStyle: { color: this.areaColor },
        },
      ],
    });
  }
}
