package com.colamanlabs.simpletcpproxy.proxy;

import io.netty.util.concurrent.EventExecutor;
import io.netty.util.concurrent.EventExecutorChooserFactory;

/**
 * worker 이벤트 루프 그룹에 WorkerAssigner 를 chooser 로 끼워 넣는 팩토리.
 * <p>
 * Netty 가 그룹 생성자 안에서 newChooser 를 한 번 호출하며 워커 배열을 넘겨준다.
 * 그때 만든 WorkerAssigner 를 보관해, 수락 제어·워커 반납에서 같은 인스턴스를 쓰도록 getAssigner 로 꺼내 준다.
 */
public class WorkerAssignerFactory implements EventExecutorChooserFactory
{
    /**
     * newChooser 에서 한 번만 정해진다 (그룹 생성 전에는 null)
     */
    private WorkerAssigner assigner;

    @Override
    public EventExecutorChooser newChooser(EventExecutor[] executors)
    {
        if (assigner != null)
        {
            throw new IllegalStateException("WorkerAssignerFactory 는 그룹 하나에만 쓸 수 있습니다");
        }
        assigner = new WorkerAssigner(executors);
        return assigner;
    }

    public WorkerAssigner getAssigner()
    {
        if (assigner == null)
        {
            throw new IllegalStateException("이벤트 루프 그룹이 아직 생성되지 않았습니다");
        }
        return assigner;
    }
}
